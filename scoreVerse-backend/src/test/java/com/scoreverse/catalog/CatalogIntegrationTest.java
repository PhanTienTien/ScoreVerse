package com.scoreverse.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.UserRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogIntegrationTest {

    private static final String ADMIN_EMAIL = "admin-catalog@test.scoreverse";
    private static final String ADMIN_PASSWORD = "adminpass123";

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("scoreverse")
            .withUsername("scoreverse")
            .withPassword("scoreverse");

    @DynamicPropertySource
    static void datasourceProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    String adminAccessToken;

    @BeforeEach
    void ensureAdminAndToken() throws Exception {
        if (userRepository.findByEmail(ADMIN_EMAIL).isEmpty()) {
            Instant now = Instant.now();
            UserEntity admin = new UserEntity();
            admin.setId(UUID.randomUUID());
            admin.setEmail(ADMIN_EMAIL);
            admin.setPasswordHash(passwordEncoder.encode(ADMIN_PASSWORD));
            admin.setRole(UserRole.ADMIN);
            admin.setStatus(UserStatus.ACTIVE);
            admin.setCreatedAt(now);
            admin.setUpdatedAt(now);
            userRepository.save(admin);
        }

        String loginJson = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        adminAccessToken = objectMapper.readTree(loginJson).get("accessToken").asText();
    }

    @Test
    void adminCreatesProductPublishAndPublicCanView() throws Exception {
        String slug = "test-piece-" + System.nanoTime();

        String createProduct = """
                {
                  "title":"Moonlight Sonata",
                  "description":"Piano solo arrangement",
                  "productType":"SHEET_MUSIC",
                  "slug":"%s",
                  "tags":["classical","piano"]
                }
                """.formatted(slug);

        String productJson = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProduct))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value(slug))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String productId = objectMapper.readTree(productJson).get("id").asText();

        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/variants")
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku":"SKU-%s",
                                  "title":"Easy Key C",
                                  "priceAmount":150000,
                                  "instrument":"piano",
                                  "genre":"classical",
                                  "difficulty":"intermediate",
                                  "musicalKey":"C"
                                }
                                """.formatted(System.nanoTime())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/admin/products/" + productId + "/publish")
                        .header("Authorization", "Bearer " + adminAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/products")
                        .param("instrument", "piano")
                        .param("tag", "classical"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].slug").value(slug));

        mockMvc.perform(get("/api/v1/products/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variants[0].priceAmount").value(150000));

        mockMvc.perform(get("/api/v1/products/draft-not-published"))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonAdminCannotCreateProduct() throws Exception {
        String registerJson = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"cust-%s@test.com","password":"password123"}
                                """.formatted(System.nanoTime())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String customerToken = objectMapper.readTree(registerJson).get("accessToken").asText();

        mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"X","productType":"AUDIO"}
                                """))
                .andExpect(status().isForbidden());
    }
}
