package pe.reto.experience;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Prueba el adaptador HTTP de Experiencia y la seguridad JWT reales con puertos de salida controlados.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"spring.config.name=experience", "server.shutdown=immediate"})
@AutoConfigureWebTestClient
@DirtiesContext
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

    /**
     * Comprueba el estado del servicio sin revelar detalles de componentes ni de configuración.
     */
    @Test
    void exposesOnlyMinimalHealth() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk()
            .expectBody().jsonPath("$.status").isEqualTo("UP").jsonPath("$.components").doesNotExist();
        client.get().uri("/actuator/env").exchange().expectStatus().isUnauthorized().expectBody(Void.class);
    }

    /**
     * Suministra credenciales efímeras de prueba sin requerir configuración de producción.
     */
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> EXPERIENCE_KEY);
        registry.add("app.support.secret", () -> SUPPORT_KEY);
        registry.add("app.login.username", () -> ACTOR);
        registry.add("app.login.password", () -> PASSWORD);
    }

    /**
     * Verifica la autenticación, las rutas HTTP, la propagación del solicitante y la validación de entradas.
     */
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
            .exchange().expectStatus().isCreated().expectBody(Void.class);
        client.get().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth(token)).exchange().expectStatus().isOk()
            .expectBody(Void.class);
        client.put().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth(token))
            .bodyValue(Map.of("rate", 3.75)).exchange().expectStatus().isOk().expectBody(Void.class);
        client.post().uri(CONVERSIONS).headers(headers -> headers.setBearerAuth(token))
            .bodyValue(Map.of("userId", 1, "amount", 10, "sourceCurrency", "USD", "targetCurrency", "PEN"))
            .exchange().expectStatus().isCreated().expectBody().jsonPath("$.requestedBy").isEqualTo(ACTOR);
        client.get().uri(CONVERSIONS + "/" + id).headers(headers -> headers.setBearerAuth(token)).exchange().expectStatus().isOk()
            .expectBody(Void.class);
        client.post().uri(CONVERSIONS).headers(headers -> headers.setBearerAuth(token))
            .bodyValue(Map.of("userId", 1, "amount", -1, "sourceCurrency", "USD", "targetCurrency", "PEN"))
            .exchange().expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("INVALID_REQUEST");
    }

    /**
     * Rechaza solicitudes anónimas, tokens inválidos y credenciales incorrectas.
     */
    @Test
    void rejectsUnauthorizedRequests() {
        client.get().uri(RATES + "/USD/PEN").exchange().expectStatus().isUnauthorized().expectBody(Void.class);
        client.get().uri(RATES + "/USD/PEN").headers(headers -> headers.setBearerAuth("invalid"))
            .exchange().expectStatus().isUnauthorized().expectBody(Void.class);
        client.post().uri("/auth/token").bodyValue(Map.of("username", ACTOR, "password", UUID.randomUUID().toString()))
            .exchange().expectStatus().isUnauthorized().expectBody().jsonPath("$.code").isEqualTo("INVALID_CREDENTIALS");
    }

    /**
     * Obtiene un JWT válido mediante el endpoint de autenticación real.
     */
    private String login() {
        var response = client.post().uri("/auth/token").bodyValue(Map.of("username", ACTOR, "password", PASSWORD))
            .exchange().expectStatus().isOk().expectBody(AuthController.Token.class).returnResult().getResponseBody();
        return response.accessToken();
    }

    /**
     * Genera una clave aleatoria para cada aplicación de pruebas.
     */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
