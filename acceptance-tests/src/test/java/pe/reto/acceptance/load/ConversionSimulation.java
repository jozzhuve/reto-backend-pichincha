package pe.reto.acceptance.load;

import io.gatling.javaapi.core.Simulation;
import java.time.Duration;
import org.springframework.web.reactive.function.client.WebClient;
import pe.reto.acceptance.LocalTestEnvironment;
import static io.gatling.javaapi.core.CoreDsl.StringBody;
import static io.gatling.javaapi.core.CoreDsl.constantUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.global;
import static io.gatling.javaapi.core.CoreDsl.jsonPath;
import static io.gatling.javaapi.core.CoreDsl.rampUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

/** Prueba de carga con Gatling del flujo HTTP de conversión y auditoría, aislada de GoREST real. */
public class ConversionSimulation extends Simulation {
    private static final int DEFAULT_USERS_PER_SECOND = 20;
    private static final int DEFAULT_RAMP_SECONDS = 10;
    private static final int DEFAULT_DURATION_SECONDS = 30;
    private static final int DEFAULT_P95_MILLIS = 1500;
    private static final double MAX_FAILURE_PERCENT = 1.0;
    private static final String RATE_BODY = "{\"sourceCurrency\":\"USD\",\"targetCurrency\":\"PEN\",\"rate\":3.75}";
    private static final String CONVERSION_BODY = "{\"userId\":1,\"amount\":100,\"sourceCurrency\":\"USD\",\"targetCurrency\":\"PEN\"}";

    private final LocalTestEnvironment environment;

    /** Inicia ambas APIs, registra una tasa, aplica carga y comprueba los umbrales de rendimiento. */
    public ConversionSimulation() {
        environment = new LocalTestEnvironment();
        try {
            configureSimulation();
        } catch (RuntimeException error) {
            try {
                environment.close();
            } catch (RuntimeException closeError) {
                error.addSuppressed(closeError);
            }
            throw error;
        }
    }

    /** Configura el escenario y registra sus aserciones después de preparar la tasa. */
    private void configureSimulation() {
        String token = environment.loadToken();
        seed(environment.experienceUrl(), token);
        int users = Integer.getInteger("load.usersPerSecond", DEFAULT_USERS_PER_SECOND);
        int ramp = Integer.getInteger("load.rampSeconds", DEFAULT_RAMP_SECONDS);
        int duration = Integer.getInteger("load.durationSeconds", DEFAULT_DURATION_SECONDS);
        int p95 = Integer.getInteger("load.p95Millis", DEFAULT_P95_MILLIS);
        var protocol = http.baseUrl(environment.experienceUrl()).disableWarmUp().acceptHeader("application/json")
                .contentTypeHeader("application/json").authorizationHeader("Bearer " + token);
        var flow = scenario("conversion and historical audit")
                .exec(http("convert").post("/api/v1/conversions").body(StringBody(CONVERSION_BODY))
                        .check(status().is(201), jsonPath("$.code").is("CONVERSION_SUCCESS"),
                                jsonPath("$.convertedAmount").ofDouble().is(375.0), jsonPath("$.id").saveAs("conversionId")))
                .exitHereIfFailed()
                .exec(http("retrieve audited conversion").get("/api/v1/conversions/#{conversionId}")
                        .check(status().is(200), jsonPath("$.requestedBy").is(environment.username())));
        setUp(flow.injectOpen(rampUsersPerSec(1).to(users).during(Duration.ofSeconds(ramp)),
                constantUsersPerSec(users).during(Duration.ofSeconds(duration))))
                .protocols(protocol)
                .assertions(global().failedRequests().percent().lte(MAX_FAILURE_PERCENT),
                        global().responseTime().percentile(95.0).lte(p95),
                        global().successfulRequests().count().gt(0L));
    }

    /** Cierra las APIs y el simulador de GoREST al finalizar la prueba de carga. */
    @Override
    public void after() {
        environment.close();
    }

    /** Registra la tasa antes de medir; la preparación no forma parte de las métricas de carga. */
    private void seed(String url, String token) {
        WebClient.create(url).post().uri("/api/v1/exchange-rates").headers(headers -> {
            headers.setBearerAuth(token);
            headers.set("Content-Type", "application/json");
        }).bodyValue(RATE_BODY).retrieve().toBodilessEntity().block(Duration.ofSeconds(10));
    }
}
