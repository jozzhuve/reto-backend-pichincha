package pe.reto.experience;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import pe.reto.common.ApiException;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.RateRequest;
import pe.reto.common.Contracts.RateValue;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba las operaciones remotas, los errores de negocio esperados y las fallas inesperadas de Soporte.
 */
class SupportClientTest {
    private static final String KEY = key();
    private static final String ACTOR = "actor";
    private static final String RATE = """
        {"sourceCurrency":"USD","targetCurrency":"PEN","rate":3.75,"updatedBy":"actor","updatedAt":"2026-01-01T00:00:00Z"}
        """;

    /**
     * Prueba la creación, actualización y consulta de tasas mediante el mismo cliente autenticado.
     */
    @Test
    void mapsRateResponses() {
        var client = client(HttpStatus.OK, RATE);
        StepVerifier.create(client.getRate("USD", "PEN", ACTOR))
            .assertNext(rate -> assertThat(rate.rate()).isEqualByComparingTo("3.75")).verifyComplete();
        StepVerifier.create(client.createRate(new RateRequest("USD", "PEN", BigDecimal.ONE), ACTOR))
            .expectNextCount(1).verifyComplete();
        StepVerifier.create(client.updateRate("USD", "PEN", new RateValue(BigDecimal.ONE), ACTOR))
            .expectNextCount(1).verifyComplete();
    }

    /**
     * Prueba ambas rutas de conversión con una respuesta histórica serializada válida.
     */
    @Test
    void mapsConversionResponses() {
        String body = """
            {"id":"d5d5aaf8-99bb-49fa-ac8f-87f69f9f06da","userId":1,"userName":"Verified","requestedBy":"actor",
            "amount":10,"convertedAmount":37.50,"sourceCurrency":"USD","targetCurrency":"PEN","exchangeRate":3.75,
            "createdAt":"2026-01-01T00:00:00Z","code":"CONVERSION_SUCCESS","message":"Conversión realizada correctamente."}
            """;
        var client = client(HttpStatus.CREATED, body);
        StepVerifier.create(client.convert(new ConversionCommand(1L, "Verified", BigDecimal.TEN, "USD", "PEN"), ACTOR))
            .assertNext(result -> assertThat(result.convertedAmount()).isEqualByComparingTo("37.50")).verifyComplete();
        StepVerifier.create(client.conversion(UUID.randomUUID(), ACTOR)).expectNextCount(1).verifyComplete();
    }

    /**
     * Conserva los errores de negocio controlados y oculta detalles de fallas remotas inesperadas.
     */
    @Test
    void mapsErrors() {
        verifyError(client(HttpStatus.NOT_FOUND, "{\"code\":\"RATE_NOT_FOUND\",\"message\":\"Sin tasa\"}"), "RATE_NOT_FOUND");
        verifyError(client(HttpStatus.CONFLICT, ""), "SUPPORT_REJECTED");
        verifyError(client(HttpStatus.INTERNAL_SERVER_ERROR, "{}"), "SUPPORT_ERROR");
        verifyError(client(HttpStatus.OK, ""), "SUPPORT_INVALID_RESPONSE");
        verifyError(client(HttpStatus.OK, "not-json"), "SUPPORT_INVALID_RESPONSE");
    }

    /**
     * Detecta una llamada a Soporte sin respuesta, sin reintentarla.
     */
    @Test
    void timesOut() {
        var builder = WebClient.builder().exchangeFunction(request -> Mono.never());
        verifyError(new SupportClient(builder, "http://localhost", KEY, "issuer", Duration.ofMillis(20)), "SUPPORT_TIMEOUT");
    }

    /**
     * Crea un cliente respaldado por una función de intercambio dentro del mismo proceso.
     */
    private SupportClient client(HttpStatus status, String body) {
        var builder = WebClient.builder().exchangeFunction(request -> {
            assertThat(request.headers().getFirst("Authorization")).startsWith("Bearer ");
            return Mono.just(ClientResponse.create(status).header("Content-Type", MediaType.APPLICATION_JSON_VALUE).body(body).build());
        });
        return new SupportClient(builder, "http://localhost", KEY, "issuer", Duration.ofSeconds(1));
    }

    /**
     * Verifica el código de error estable.
     */
    private void verifyError(SupportClient client, String code) {
        StepVerifier.create(client.getRate("USD", "PEN", ACTOR)).expectErrorSatisfies(error -> {
            assertThat(error).isInstanceOf(ApiException.class);
            assertThat(((ApiException) error).code()).isEqualTo(code);
        }).verify();
    }

    /**
     * Crea una clave de firma aleatoria exclusiva de las pruebas.
     */
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
