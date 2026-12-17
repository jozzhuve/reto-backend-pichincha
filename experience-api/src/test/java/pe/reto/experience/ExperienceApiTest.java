package pe.reto.experience;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Tests the actual experience HTTP adapter and JWT security with controlled outbound ports. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.config.name=experience")
@AutoConfigureWebTestClient
class ExperienceApiTest {
    private static final String ACTOR = "test-actor";
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String EXPERIENCE_KEY = key();
    private static final String SUPPORT_KEY = key();
    private static final String ROOT = "/api/v1";
    private static final String RATES = ROOT + "/exchange-rates";
    private static final String CONVERSIONS = ROOT + "/conversions";

    @Autowired
    private WebTestClient client;

    @MockitoBean
    private UserDirectory directory;

    @MockitoBean
    private ExchangeGateway gateway;

    /** Reports service health without disclosing component or configuration details. */
    @Test
    void exposesOnlyMinimalHealth() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP").jsonPath("$.components").doesNotExist();
        client.get().uri("/actuator/env").exchange().expectStatus().isUnauthorized();
    }

    /** Supplies ephemeral test-only credentials; no production configuration is required. */
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> EXPERIENCE_KEY);
        registry.add("app.support.secret", ExperienceApiTest::key);
        registry.add("app.login.username", () -> ACTOR);
        registry.add("app.login.password", () -> PASSWORD);
    }

    /** Verifies authentication, HTTP endpoints, actor propagation and input validation. */
    @Test
    void usesAuthenticatedRoutes() {
        String token = login();
        var rate = new RateView("USD", "PEN", new BigDecimal("3.75"), ACTOR, OffsetDateTime.now());
        UUID id = UUID.randomUUID();
        var conversion = new ConversionView(id, 1L, "Verified", ACTOR, BigDecimal.TEN, new BigDecimal("37.50"),
                "USD", "PEN", rate.rate(), OffsetDateTime.now(), "CONVERSION_SUCCESS", "Conversión realizada correctamente.");
        when(directory.findUser(1L)).thenReturn(Mono.just(new UserDirectory.User(1L, "Verified")));
        when(gateway.createRate(any(), eq(ACTOR))).thenReturn(Mono.just(rate));
        when(gateway.getRate("USD", "PEN", ACTOR)).thenReturn(Mono.just(rate));
        when(gateway.updateRate(eq("USD"), eq("PEN"), any(), eq(ACTOR))).thenReturn(Mono.just(rate));
        when(gateway.convert(any(), eq(ACTOR))).thenReturn(Mono.just(conversion));
        when(gateway.conversion(id, ACTOR)).thenReturn(Mono.just(conversion));
        client.post().uri(RATES).headers(headers -> headers.setBearerAuth(token))
                .bodyValue(Map.of("sourceCurrency", "USD", "targetCurrency", "PEN", "rate", 3.75))
                .exchange().expectStatus().isCreated();
        client.get().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth(token)).exchange().expectStatus().isOk();
        client.put().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth(token))
                .bodyValue(Map.of("rate", 3.75)).exchange().expectStatus().isOk();
        client.post().uri(CONVERSIONS).headers(headers -> headers.setBearerAuth(token))
                .bodyValue(Map.of("userId", 1, "amount", 10, "sourceCurrency", "USD", "targetCurrency", "PEN"))
                .exchange().expectStatus().isCreated().expectBody().jsonPath("$.requestedBy").isEqualTo(ACTOR);
        client.get().uri(CONVERSIONS + "/" + id).headers(headers -> headers.setBearerAuth(token)).exchange().expectStatus().isOk();
        client.post().uri(CONVERSIONS).headers(headers -> headers.setBearerAuth(token))
                .bodyValue(Map.of("userId", 1, "amount", -1, "sourceCurrency", "USD", "targetCurrency", "PEN"))
                .exchange().expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
    }

    /** Rejects anonymous, invalid-token and invalid-credential requests. */
    @Test
    void rejectsUnauthorizedRequests() {
        client.get().uri(RATES + "/USD/PEN").exchange().expectStatus().isUnauthorized();
        client.get().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth("invalid"))
                .exchange().expectStatus().isUnauthorized();
        client.post().uri("/auth/token").bodyValue(Map.of("username", ACTOR, "password", UUID.randomUUID().toString()))
                .exchange().expectStatus().isUnauthorized().expectBody().jsonPath("$.code").isEqualTo("INVALID_CREDENTIALS");
    }

    /** Obtains a valid JWT using the real authentication endpoint. */
    private String login() {
        var response = client.post().uri("/auth/token").bodyValue(Map.of("username", ACTOR, "password", PASSWORD))
                .exchange().expectStatus().isOk().expectBody(AuthController.Token.class).returnResult().getResponseBody();
        return response.accessToken();
    }

    /** Generates a random secret for each test application. */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
