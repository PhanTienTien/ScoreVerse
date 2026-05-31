package com.scoreverse.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.infrastructure.MediaAssetRepository;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.media.application.MediaAsyncProcessor;
import com.scoreverse.media.infrastructure.MediaProcessingJobRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MediaIntegrationTest {

    private static final String ADMIN_EMAIL = "admin-media@test.scoreverse";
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
        registry.add("scoreverse.media.storage-root", () -> "target/test-media-storage");
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    MediaProcessingJobRepository jobRepository;

    @Autowired
    MediaAssetRepository mediaAssetRepository;

    @Autowired
    MediaAsyncProcessor mediaAsyncProcessor;

    String adminAccessToken;
    UUID variantId;

    @BeforeEach
    void setup() throws Exception {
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

        String loginBody = """
                {"email":"%s","password":"%s"}
                """.formatted(ADMIN_EMAIL, ADMIN_PASSWORD);
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn();
        adminAccessToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("accessToken").asText();

        String productBody = """
                {
                  "title": "Media Test Score",
                  "description": "Phase D integration",
                  "tags": ["piano"],
                  "variants": [{
                    "sku": "MEDIA-TEST-001",
                    "title": "Standard",
                    "instrument": "piano",
                    "genre": "classical",
                    "difficulty": "intermediate",
                    "musicalKey": "C",
                    "priceVnd": 120000
                  }]
                }
                """;
        MvcResult createResult = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(productBody))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode product = objectMapper.readTree(createResult.getResponse().getContentAsString());
        UUID productId = UUID.fromString(product.get("id").asText());
        variantId = UUID.fromString(product.path("variants").get(0).path("id").asText());

        mockMvc.perform(post("/api/v1/admin/products/{id}/publish", productId)
                        .header("Authorization", "Bearer " + adminAccessToken))
                .andExpect(status().isOk());
    }

    @Test
    void pdfUploadPreviewAndStreamAccess() throws Exception {
        byte[] pdfBytes = minimalPdf();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.pdf",
                "application/pdf",
                pdfBytes
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/admin/variants/{id}/media/upload", variantId)
                        .file(file)
                        .param("mediaType", MediaType.PDF_ORIGINAL.name())
                        .header("Authorization", "Bearer " + adminAccessToken))
                .andExpect(status().isCreated())
                .andReturn();

        UUID originalAssetId = UUID.fromString(
                objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asText()
        );

        UUID jobId = jobRepository.findAll().stream()
                .filter(j -> j.getMediaAsset().getId().equals(originalAssetId))
                .findFirst()
                .orElseThrow()
                .getId();
        mediaAsyncProcessor.runPdfPreviewJob(jobId);

        UUID previewAssetId = mediaAssetRepository.findAll().stream()
                .filter(a -> a.getMediaType() == MediaType.PDF_PREVIEW_PAGE)
                .findFirst()
                .map(a -> a.getId())
                .orElseThrow();

        mockMvc.perform(get("/api/v1/media/{id}/preview", previewAssetId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"));

        mockMvc.perform(get("/api/v1/media/{id}/stream", originalAssetId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/media/{id}/download", originalAssetId)
                        .header("Authorization", "Bearer " + adminAccessToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"));
    }

    @Test
    void audioPreviewIsPublicWithoutAuth() throws Exception {
        byte[] mp3 = "ID3".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "preview.mp3", "audio/mpeg", mp3);
        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/admin/variants/{id}/media/upload", variantId)
                        .file(file)
                        .param("mediaType", MediaType.AUDIO_PREVIEW.name())
                        .header("Authorization", "Bearer " + adminAccessToken))
                .andExpect(status().isCreated())
                .andReturn();

        UUID assetId = UUID.fromString(
                objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asText()
        );

        mockMvc.perform(get("/api/v1/media/{id}/preview", assetId))
                .andExpect(status().isOk());

        assertThat(mediaAssetRepository.findById(assetId)).isPresent();
    }

    private static byte[] minimalPdf() throws Exception {
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }
}
