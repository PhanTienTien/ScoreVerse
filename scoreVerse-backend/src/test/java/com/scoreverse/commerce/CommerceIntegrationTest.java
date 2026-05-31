package com.scoreverse.commerce;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoreverse.commerce.infrastructure.PaymentRepository;
import com.scoreverse.commerce.infrastructure.vnpay.VnPayProperties;
import com.scoreverse.commerce.infrastructure.vnpay.VnPaySignatureService;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.subscription.domain.EntitlementPermission;
import com.scoreverse.subscription.infrastructure.EntitlementRepository;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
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
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CommerceIntegrationTest {

    private static final String ADMIN_EMAIL = "admin-commerce@test.scoreverse";
    private static final String CUSTOMER_EMAIL = "customer-commerce@test.scoreverse";
    private static final String PASSWORD = "password123";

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

    @Autowired
    VnPayProperties vnPayProperties;

    @Autowired
    VnPaySignatureService vnPaySignatureService;

    @Autowired
    PaymentRepository paymentRepository;

    @Autowired
    EntitlementRepository entitlementRepository;

    String adminToken;
    String customerToken;
    UUID variantId;

    @BeforeEach
    void setup() throws Exception {
        ensureUser(ADMIN_EMAIL, UserRole.ADMIN);
        ensureUser(CUSTOMER_EMAIL, UserRole.CUSTOMER);
        adminToken = login(ADMIN_EMAIL);
        customerToken = login(CUSTOMER_EMAIL);
        variantId = createPublishedProductVariant();
    }

    @Test
    void checkoutIpnGrantsEntitlement() throws Exception {
        String addCartBody = """
                {"variantId":"%s","quantity":1}
                """.formatted(variantId);
        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addCartBody))
                .andExpect(status().isOk());

        MvcResult checkoutResult = mockMvc.perform(post("/api/v1/checkout")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vnpayPaymentUrl").isNotEmpty())
                .andReturn();

        JsonNode checkout = objectMapper.readTree(checkoutResult.getResponse().getContentAsString());
        String orderNumber = checkout.get("orderNumber").asText();
        UUID orderId = UUID.fromString(checkout.get("orderId").asText());

        var payment = paymentRepository.findByGatewayTxnRef(orderNumber).orElseThrow();
        assertThat(payment.getAmount()).isEqualTo(120000L);

        Map<String, String> ipnParams = signedIpnParams(orderNumber, payment.getAmount());
        mockMvc.perform(post("/api/v1/payments/vnpay/ipn")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("vnp_TxnRef", ipnParams.get("vnp_TxnRef"))
                        .param("vnp_Amount", ipnParams.get("vnp_Amount"))
                        .param("vnp_ResponseCode", ipnParams.get("vnp_ResponseCode"))
                        .param("vnp_SecureHash", ipnParams.get("vnp_SecureHash")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("00"));

        mockMvc.perform(get("/api/v1/orders/{id}", orderId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        UUID customerId = userRepository.findByEmail(CUSTOMER_EMAIL).orElseThrow().getId();
        assertThat(entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                customerId,
                EntitlementPermission.FULL_PDF,
                com.scoreverse.subscription.domain.ResourceType.VARIANT,
                variantId
        )).isTrue();
    }

    private Map<String, String> signedIpnParams(String txnRef, long amountVnd) {
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Amount", String.valueOf(amountVnd * 100L));
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_TxnRef", txnRef);
        String hash = vnPaySignatureService.sign(params, vnPayProperties.getHashSecret());
        params.put("vnp_SecureHash", hash);
        return params;
    }

    private UUID createPublishedProductVariant() throws Exception {
        String productBody = """
                {
                  "title": "Commerce Test Score",
                  "description": "Phase E",
                  "tags": ["piano"],
                  "variants": [{
                    "sku": "COMMERCE-TEST-%s",
                    "title": "Standard",
                    "instrument": "piano",
                    "genre": "classical",
                    "difficulty": "intermediate",
                    "musicalKey": "C",
                    "priceVnd": 120000
                  }]
                }
                """.formatted(UUID.randomUUID().toString().substring(0, 8));

        MvcResult createResult = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode product = objectMapper.readTree(createResult.getResponse().getContentAsString());
        UUID productId = UUID.fromString(product.get("id").asText());
        UUID createdVariantId = UUID.fromString(product.path("variants").get(0).path("id").asText());
        mockMvc.perform(post("/api/v1/admin/products/{id}/publish", productId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        return createdVariantId;
    }

    private void ensureUser(String email, UserRole role) {
        if (userRepository.findByEmail(email).isEmpty()) {
            Instant now = Instant.now();
            UserEntity user = new UserEntity();
            user.setId(UUID.randomUUID());
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(PASSWORD));
            user.setRole(role);
            user.setStatus(UserStatus.ACTIVE);
            user.setCreatedAt(now);
            user.setUpdatedAt(now);
            userRepository.save(user);
        }
    }

    private String login(String email) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, PASSWORD);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
    }
}
