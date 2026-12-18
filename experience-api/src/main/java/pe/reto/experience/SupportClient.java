package pe.reto.experience;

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

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

/**
 * Adaptador reactivo autenticado de Soporte; utiliza una clave distinta de la de los tokens públicos.
 */
@Component
public class SupportClient implements ExchangeGateway {
    private static final String RATES = "/internal/v1/exchange-rates";
    private static final String RATE = RATES + "/{source}/{target}";
    private static final String CONVERSIONS = "/internal/v1/conversions";
    private static final Duration TOKEN_TTL = Duration.ofMinutes(1);
    private final WebClient client;
    private final JwtTokens tokens;
    private final Duration timeout;

    /**
     * Configura el cliente remoto y el emisor de tokens entre servicios.
     */
    public SupportClient(WebClient.Builder builder, @Value("${app.support.url}") String url,
                         @Value("${app.support.secret}") String secret, @Value("${app.jwt.issuer}") String issuer,
                         @Value("${app.dependency-timeout}") Duration timeout) {
        client = builder.clone().baseUrl(url).build();
        tokens = new JwtTokens(secret, issuer);
        this.timeout = timeout;
    }

    /**
     * Registra un tipo de cambio en Soporte.
     */
    @Override
    public Mono<RateView> createRate(RateRequest request, String actor) {
        return call(HttpMethod.POST, RATES, request, RateView.class, actor);
    }

    /**
     * Consulta un tipo de cambio existente.
     */
    @Override
    public Mono<RateView> getRate(String source, String target, String actor) {
        return call(HttpMethod.GET, RATE, null, RateView.class, actor, source, target);
    }

    /**
     * Reemplaza un tipo de cambio existente.
     */
    @Override
    public Mono<RateView> updateRate(String source, String target, RateValue request, String actor) {
        return call(HttpMethod.PUT, RATE, request, RateView.class, actor, source, target);
    }

    /**
     * Crea una conversión sin reintentar automáticamente las escrituras.
     */
    @Override
    public Mono<ConversionView> convert(ConversionCommand command, String actor) {
        return call(HttpMethod.POST, CONVERSIONS, command, ConversionView.class, actor);
    }

    /**
     * Consulta una conversión perteneciente al solicitante actual.
     */
    @Override
    public Mono<ConversionView> conversion(UUID id, String actor) {
        return call(HttpMethod.GET, CONVERSIONS + "/{id}", null, ConversionView.class, actor, id);
    }

    /**
     * Realiza una llamada autenticada con latencia limitada y errores de dependencia estables.
     */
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

    /**
     * Conserva los errores de negocio esperados y traduce fallas inesperadas de la dependencia.
     */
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

    /**
     * Limita los estados de error reenviados a los publicados en el contrato de Soporte.
     */
    private boolean isBusinessStatus(ClientResponse response) {
        return response.statusCode().equals(HttpStatus.BAD_REQUEST) || response.statusCode().equals(HttpStatus.NOT_FOUND)
            || response.statusCode().equals(HttpStatus.CONFLICT);
    }

    /**
     * Crea un error seguro por conectividad o fallas remotas inesperadas.
     */
    private ApiException unavailable() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "SUPPORT_ERROR", "No se pudo completar la operación en soporte.");
    }

    /**
     * Crea un error seguro ante una respuesta vacía o ilegible.
     */
    private ApiException invalidResponse() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "SUPPORT_INVALID_RESPONSE", "Soporte devolvió una respuesta inválida.");
    }
}
