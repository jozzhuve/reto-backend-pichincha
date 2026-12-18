package pe.reto.experience;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.codec.DecodingException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import pe.reto.common.ApiException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

/**
 * Adaptador reactivo de consulta de usuarios en GoREST v2; valida la identidad y limita la latencia.
 */
@Component
public class GoRestClient implements UserDirectory {
    private static final int MAX_NAME_LENGTH = 200;
    private final WebClient client;
    private final Duration timeout;

    /**
     * Construye un cliente aislado con la URL y el tiempo de espera configurados.
     */
    public GoRestClient(WebClient.Builder builder, @Value("${app.gorest-url}") String url,
                        @Value("${app.dependency-timeout}") Duration timeout) {
        client = builder.clone().baseUrl(url).build();
        this.timeout = timeout;
    }

    /**
     * Consulta y valida al usuario externo sin aceptar datos malformados del proveedor.
     */
    @Override
    public Mono<User> findUser(Long id) {
        return client.get().uri("/users/{id}", id).exchangeToMono(this::readResponse)
            .switchIfEmpty(Mono.error(invalidResponse()))
            .flatMap(user -> validUser(user, id) ? Mono.just(user) : Mono.error(invalidResponse()))
            .timeout(timeout)
            .onErrorMap(TimeoutException.class, error ->
                new ApiException(HttpStatus.GATEWAY_TIMEOUT, "GOREST_TIMEOUT", "GoREST excedió el tiempo de espera."))
            .onErrorMap(WebClientRequestException.class, error -> unavailable())
            .onErrorMap(DecodingException.class, error -> invalidResponse());
    }

    /**
     * Traduce los estados del proveedor sin exponer cuerpos de respuesta ni credenciales.
     */
    private Mono<User> readResponse(ClientResponse response) {
        if (response.statusCode().is2xxSuccessful()) {
            return response.bodyToMono(User.class);
        }
        ApiException error = response.statusCode().equals(HttpStatus.NOT_FOUND)
            ? ApiException.missing("USER_NOT_FOUND", "El usuario no existe en GoREST.") : unavailable();
        return response.releaseBody().then(Mono.error(error));
    }

    /**
     * Valida el identificador devuelto y la presencia y longitud del nombre.
     */
    private boolean validUser(User user, Long id) {
        return id.equals(user.id()) && user.name() != null && validName(user.name());
    }

    /**
     * Comprueba el nombre antes de enviarlo en el contrato de Soporte.
     */
    private boolean validName(String name) {
        return !name.isBlank() && name.length() <= MAX_NAME_LENGTH;
    }

    /**
     * Devuelve un error de dependencia seguro ante indisponibilidad o exceso de solicitudes.
     */
    private ApiException unavailable() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "GOREST_ERROR", "No se pudo consultar el usuario en GoREST.");
    }

    /**
     * Devuelve un error seguro ante respuestas vacías, inconsistentes o ilegibles del proveedor.
     */
    private ApiException invalidResponse() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "GOREST_INVALID_RESPONSE", "GoREST devolvió datos de usuario inválidos.");
    }
}
