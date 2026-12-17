package pe.reto.support;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import pe.reto.common.JwtTokens;

/** Integration tests of actual WebFlux security, H2 schema, R2DBC adapter and business errors. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.config.name=support")
@AutoConfigureWebTestClient
class SupportApiTest {
    private static final String ROOT = "/internal/v1";
    private static final String RATES = ROOT + "/exchange-rates";
    private static final String CONVERSIONS = ROOT + "/conversions";
    private static final String ISSUER = "pichincha-demo";
    private static String secret;

    @Autowired
    private WebTestClient client;

    /** Reports service health without disclosing component or configuration details. */
    @Test
    void exposesOnlyMinimalHealth() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP").jsonPath("$.components").doesNotExist();
        client.get().uri("/actuator/env").exchange().expectStatus().isUnauthorized();
    }

    /** Generates ephemeral test credentials and an isolated H2 database. */
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        secret = Base64.getEncoder().encodeToString(key);
        registry.add("app.jwt.secret", () -> secret);
        registry.add("spring.r2dbc.url", () -> "r2dbc:h2:mem:///support-tests;DB_CLOSE_DELAY=-1");
    }

    /** Exercises create, duplicate, update, query, conversion, audit and immutable history. */
    @Test
    void rateLifecycleAndConversion() {
        String actorToken = token("actor");
        client.post().uri(RATES).headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("sourceCurrency", "USD", "targetCurrency", "PEN", "rate", 3.75))
                .exchange().expectStatus().isCreated().expectBody().jsonPath("$.updatedBy").isEqualTo("actor");
        client.post().uri(RATES).headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("sourceCurrency", "USD", "targetCurrency", "PEN", "rate", 3.75))
                .exchange().expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo("RATE_EXISTS");
        var result = client.post().uri(CONVERSIONS).headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("sourceCurrency", "USD", "targetCurrency", "PEN", "amount", 100, "userId", 1, "userName", "User"))
                .exchange().expectStatus().isCreated().expectBody(Map.class).returnResult().getResponseBody();
        String id = String.valueOf(result.get("id"));
        client.put().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("rate", 4)).exchange().expectStatus().isOk();
        client.get().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.rate").isEqualTo(4);
        client.get().uri(CONVERSIONS + "/" + id).headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.convertedAmount").isEqualTo(375)
                .jsonPath("$.code").isEqualTo("CONVERSION_SUCCESS").jsonPath("$.requestedBy").isEqualTo("actor");
        client.get().uri(CONVERSIONS + "/" + id).headers(headers -> headers.setBearerAuth(token("other")))
                .exchange().expectStatus().isNotFound();
    }

    /** Exercises input validation, missing resources and JWT enforcement. */
    @Test
    void rejectsFailures() {
        String actorToken = token("actor");
        client.get().uri(RATES + "/EUR/JPY").exchange().expectStatus().isUnauthorized();
        client.get().uri(RATES + "/EUR/JPY").headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("RATE_NOT_FOUND");
        client.put().uri(RATES + "/EUR/JPY").headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("rate", 2)).exchange().expectStatus().isNotFound();
        client.get().uri(RATES + "/USD/USD").headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_PAIR");
        client.post().uri(RATES).headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("sourceCurrency", "USD", "targetCurrency", "PEN", "rate", -1))
                .exchange().expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        client.get().uri(CONVERSIONS + "/" + UUID.randomUUID()).headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isNotFound();
    }

    /** Signs a token for the specified actor using test-only material. */
    private String token(String actor) {
        return new JwtTokens(secret, ISSUER).issue(actor, "support", Duration.ofMinutes(1));
    }
}
