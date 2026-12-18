package pe.reto.acceptance;

import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.netty.http.server.HttpServerRequest;
import reactor.netty.http.server.HttpServerResponse;

import java.time.Duration;

/**
 * Simulador HTTP determinista exclusivo del proveedor externo GoREST.
 */
final class GoRestFixture {
    /**
     * Impide instanciar esta clase de utilidad.
     */
    private GoRestFixture() {
        // Clase de utilidad.
    }

    /**
     * Inicia el proveedor local en un puerto de loopback asignado dinámicamente.
     */
    static DisposableServer start() {
        return HttpServer.create().host("127.0.0.1").port(0)
            .route(routes -> routes.get("/public/v2/users/{id}", GoRestFixture::reply)).bindNow();
    }

    /**
     * Simula éxito, ausencia, falla del proveedor, tiempo de espera y respuestas inválidas.
     */
    private static Mono<Void> reply(HttpServerRequest request, HttpServerResponse response) {
        return switch (request.param("id")) {
            case "1" -> json(response, 200, "{\"id\":1,\"name\":\"Usuario de prueba\",\"status\":\"active\"}");
            case "2" -> json(response, 404, "{}");
            case "3" -> json(response, 503, "{}");
            case "4" -> Mono.delay(Duration.ofSeconds(3))
                .then(Mono.defer(() -> json(response, 200, "{\"id\":4,\"name\":\"Tarde\"}")));
            case "5" -> json(response, 200, "{\"id\":99,\"name\":\"Incorrecto\"}");
            case "6" -> json(response, 200, "invalid-json");
            default -> json(response, 404, "{}");
        };
    }

    /**
     * Escribe una respuesta JSON de prueba sin bloquear el bucle de eventos de Netty.
     */
    private static Mono<Void> json(HttpServerResponse response, int status, String payload) {
        return response.status(status).header("Content-Type", "application/json").sendString(Mono.just(payload)).then();
    }
}
