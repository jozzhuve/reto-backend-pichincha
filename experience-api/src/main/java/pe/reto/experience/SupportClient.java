package pe.reto.experience;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.codec.DecodingException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import pe.reto.common.ApiException;
import pe.reto.common.Contracts.ApiError;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateRequest;
import pe.reto.common.Contracts.RateValue;
import pe.reto.common.Contracts.RateView;
import pe.reto.common.JwtTokens;
import reactor.core.publisher.Mono;

/** Reactive authenticated adapter for support; uses a key separate from public tokens. */
@Component
public class SupportClient implements ExchangeGateway {
    private static final String RATES = "/internal/v1/exchange-rates";
    private static final String RATE = RATES + "/{source}/{target}";
    private static final String CONVERSIONS = "/internal/v1/conversions";
    private static final Duration TOKEN_TTL = Duration.ofMinutes(1);
    private final WebClient client;
    private final JwtTokens tokens;
    private final Duration timeout;

    /** Configures the remote client and service-to-service token issuer. */
    public SupportClient(WebClient.Builder builder, @Value("${app.support.url}") String url,
                         @Value("${app.support.secret}") String secret, @Value("${app.jwt.issuer}") String issuer,
                         @Value("${app.dependency-timeout}") Duration timeout) {
        client = builder.clone().baseUrl(url).build();
        tokens = new JwtTokens(secret, issuer);
        this.timeout = timeout;
    }

    /** Registers a rate in the support service. */
    @Override
    public Mono<RateView> createRate(RateRequest request, String actor) {
        return call(HttpMethod.POST, RATES, request, RateView.class, actor);
    }

    /** Retrieves an existing rate. */
    @Override
    public Mono<RateView> getRate(String source, String target, String actor) {
        return call(HttpMethod.GET, RATE, null, RateView.class, actor, source, target);
    }

    /** Replaces an existing rate. */
    @Override
    public Mono<RateView> updateRate(String source, String target, RateValue request, String actor) {
        return call(HttpMethod.PUT, RATE, request, RateView.class, actor, source, target);
    }

    /** Creates a conversion, without automatically retrying writes. */
    @Override
    public Mono<ConversionView> convert(ConversionCommand command, String actor) {
        return call(HttpMethod.POST, CONVERSIONS, command, ConversionView.class, actor);
    }

    /** Retrieves a conversion owned by the current actor. */
    @Override
    public Mono<ConversionView> conversion(UUID id, String actor) {
        return call(HttpMethod.GET, CONVERSIONS + "/{id}", null, ConversionView.class, actor, id);
    }

    /** Performs an authenticated call with bounded latency and stable dependency errors. */
    private <T> Mono<T> call(HttpMethod method, String path, Object body, Class<T> type, String actor, Object... variables) {
        return Mono.defer(() -> {
            WebClient.RequestBodySpec spec = client.method(method).uri(path, variables)
                    .headers(headers -> headers.setBearerAuth(tokens.issue(actor, "support", TOKEN_TTL)));
            WebClient.RequestHeadersSpec<?> request = body == null ? spec : spec.contentType(MediaType.APPLICATION_JSON).bodyValue(body);
            return request.exchangeToMono(response -> read(response, type));
        }).switchIfEmpty(Mono.error(invalidResponse()))
                .timeout(timeout)
                .onErrorMap(TimeoutException.class, error ->
                        new ApiException(HttpStatus.GATEWAY_TIMEOUT, "SUPPORT_TIMEOUT", "Soporte excedió el tiempo de espera."))
                .onErrorMap(WebClientRequestException.class, error -> unavailable())
                .onErrorMap(DecodingException.class, error -> invalidResponse());
    }

    /** Preserves expected business error contracts and maps unexpected dependency failures. */
    private <T> Mono<T> read(ClientResponse response, Class<T> type) {
        if (response.statusCode().is2xxSuccessful()) {
            return response.bodyToMono(type);
        }
        if (isBusinessStatus(response)) {
            ApiError fallback = new ApiError("SUPPORT_REJECTED", "Soporte rechazó la solicitud.");
            return response.bodyToMono(ApiError.class).onErrorReturn(fallback).defaultIfEmpty(fallback)
                    .flatMap(error -> Mono.error(new ApiException(HttpStatus.valueOf(response.statusCode().value()),
                            error.code(), error.message())));
        }
        return response.releaseBody().then(Mono.error(unavailable()));
    }

    /** Limits forwarded error statuses to the published support contract. */
    private boolean isBusinessStatus(ClientResponse response) {
        return response.statusCode().equals(HttpStatus.BAD_REQUEST) || response.statusCode().equals(HttpStatus.NOT_FOUND)
                || response.statusCode().equals(HttpStatus.CONFLICT);
    }

    /** Creates a safe error for connectivity or unexpected remote failures. */
    private ApiException unavailable() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "SUPPORT_ERROR", "No se pudo completar la operación en soporte.");
    }

    /** Creates a safe error for an empty or undecodable response. */
    private ApiException invalidResponse() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "SUPPORT_INVALID_RESPONSE", "Soporte devolvió una respuesta inválida.");
    }
}
