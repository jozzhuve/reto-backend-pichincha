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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import pe.reto.common.JwtTokens;

/** Pruebas de integración de la seguridad WebFlux, el esquema H2, el adaptador R2DBC y los errores de negocio reales. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.config.name=support", "server.shutdown=immediate"})
@AutoConfigureWebTestClient
@DirtiesContext
class SupportApiTest {
    private static final String ROOT = "/internal/v1";
    private static final String RATES = ROOT + "/exchange-rates";
    private static final String CONVERSIONS = ROOT + "/conversions";
    private static final String ISSUER = "pichincha-demo";
    private static String secret;

    @Autowired
    private WebTestClient client;

    /** Comprueba el estado del servicio sin revelar detalles de componentes ni de configuración. */
    @Test
    void exposesOnlyMinimalHealth() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP").jsonPath("$.components").doesNotExist();
        client.get().uri("/actuator/env").exchange().expectStatus().isUnauthorized().expectBody(Void.class);
    }

    /** Genera credenciales efímeras de prueba y una base H2 aislada. */
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        secret = Base64.getEncoder().encodeToString(key);
        registry.add("app.jwt.secret", () -> secret);
        registry.add("spring.r2dbc.url", () -> "r2dbc:h2:mem:///support-tests;DB_CLOSE_DELAY=-1");
    }

    /** Prueba creación, duplicidad, actualización, consulta, conversión, auditoría e histórico inmutable. */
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
                .bodyValue(Map.of("rate", 4)).exchange().expectStatus().isOk().expectBody(Void.class);
        client.get().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.rate").isEqualTo(4);
        client.get().uri(CONVERSIONS + "/" + id).headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.convertedAmount").isEqualTo(375)
                .jsonPath("$.code").isEqualTo("CONVERSION_SUCCESS").jsonPath("$.requestedBy").isEqualTo("actor");
        client.get().uri(CONVERSIONS + "/" + id).headers(headers -> headers.setBearerAuth(token("other")))
                .exchange().expectStatus().isNotFound().expectBody(Void.class);
    }

    /** Prueba las validaciones de entrada, los recursos inexistentes y la obligatoriedad de JWT. */
    @Test
    void rejectsFailures() {
        String actorToken = token("actor");
        client.get().uri(RATES + "/EUR/JPY").exchange().expectStatus().isUnauthorized().expectBody(Void.class);
        client.get().uri(RATES + "/EUR/JPY").headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("RATE_NOT_FOUND");
        client.put().uri(RATES + "/EUR/JPY").headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("rate", 2)).exchange().expectStatus().isNotFound().expectBody(Void.class);
        client.get().uri(RATES + "/USD/USD").headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_PAIR");
        client.post().uri(RATES).headers(headers -> headers.setBearerAuth(actorToken))
                .bodyValue(Map.of("sourceCurrency", "USD", "targetCurrency", "PEN", "rate", -1))
                .exchange().expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
        client.get().uri(CONVERSIONS + "/" + UUID.randomUUID()).headers(headers -> headers.setBearerAuth(actorToken))
                .exchange().expectStatus().isNotFound().expectBody(Void.class);
    }

    /** Firma un token para el solicitante indicado con material exclusivo de pruebas. */
    private String token(String actor) {
        return new JwtTokens(secret, ISSUER).issue(actor, "support", Duration.ofMinutes(1));
    }
}
