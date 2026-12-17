package pe.reto.experience;

import java.time.Duration;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.codec.DecodingException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import pe.reto.common.ApiException;
import reactor.core.publisher.Mono;

/** Reactive adapter for GoREST v2 user lookup; validates identity and bounds downstream latency. */
@Component
public class GoRestClient implements UserDirectory {
    private static final int MAX_NAME_LENGTH = 200;
    private final WebClient client;
    private final Duration timeout;

    /** Builds an isolated client with configured URL and timeout. */
    public GoRestClient(WebClient.Builder builder, @Value("${app.gorest-url}") String url,
                        @Value("${app.dependency-timeout}") Duration timeout) {
        client = builder.clone().baseUrl(url).build();
        this.timeout = timeout;
    }

    /** Retrieves and validates the external user without accepting malformed upstream data. */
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

    /** Maps upstream statuses without exposing response bodies or provider credentials. */
    private Mono<User> readResponse(ClientResponse response) {
        if (response.statusCode().is2xxSuccessful()) {
            return response.bodyToMono(User.class);
        }
        ApiException error = response.statusCode().equals(HttpStatus.NOT_FOUND)
                ? ApiException.missing("USER_NOT_FOUND", "El usuario no existe en GoREST.") : unavailable();
        return response.releaseBody().then(Mono.error(error));
    }

    /** Validates the returned identifier and required bounded name. */
    private boolean validUser(User user, Long id) {
        return id.equals(user.id()) && user.name() != null && validName(user.name());
    }

    /** Checks a name before passing it to the support contract. */
    private boolean validName(String name) {
        return !name.isBlank() && name.length() <= MAX_NAME_LENGTH;
    }

    /** Returns a safe dependency error for unavailable or rate-limited upstream requests. */
    private ApiException unavailable() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "GOREST_ERROR", "No se pudo consultar el usuario en GoREST.");
    }

    /** Returns a safe error for empty, inconsistent or undecodable upstream payloads. */
    private ApiException invalidResponse() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "GOREST_INVALID_RESPONSE", "GoREST devolvió datos de usuario inválidos.");
    }
}
