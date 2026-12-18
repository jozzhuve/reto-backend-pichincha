package pe.reto.support;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pe.reto.common.ApiException;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateRequest;
import pe.reto.common.Contracts.RateValue;
import pe.reto.common.Contracts.RateView;
import pe.reto.common.Money;
import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Los casos de uso dependen del puerto de persistencia, no de una implementación de base de datos.
 */
@Service
public class ExchangeService {
    private final ExchangePort repository;

    /**
     * Construye los casos de uso con el puerto de persistencia inyectado.
     */
    public ExchangeService(ExchangePort repository) {
        this.repository = repository;
    }

    /**
     * Devuelve la tasa configurada o un error funcional HTTP 404.
     */
    public Mono<RateView> getRate(String source, String target) {
        return validatePair(source, target).then(Mono.defer(() -> repository.findRate(source, target)))
            .switchIfEmpty(Mono.error(missingRate()));
    }

    /**
     * Crea un par de monedas e informa un conflicto funcional si ya existe.
     */
    public Mono<RateView> createRate(RateRequest request, String actor) {
        return validatePair(request.sourceCurrency(), request.targetCurrency()).then(Mono.defer(() -> {
            var rate = new RateView(request.sourceCurrency(), request.targetCurrency(), request.rate(), actor, now());
            return repository.insertRate(rate).onErrorMap(DuplicateKeyException.class,
                error -> new ApiException(HttpStatus.CONFLICT, "RATE_EXISTS", "El tipo de cambio ya existe."));
        }));
    }

    /**
     * Actualiza el tipo de cambio y la auditoría de su última modificación.
     */
    public Mono<RateView> updateRate(String source, String target, RateValue value, String actor) {
        return validatePair(source, target).then(Mono.defer(() ->
                repository.updateRate(new RateView(source, target, value.rate(), actor, now()))))
            .switchIfEmpty(Mono.error(missingRate()));
    }

    /**
     * Persiste el resultado usando una única tasa, incluso si se modifica de forma concurrente.
     */
    public Mono<ConversionView> convert(ConversionCommand command, String actor) {
        return getRate(command.sourceCurrency(), command.targetCurrency())
            .flatMap(rate -> Mono.fromCallable(() -> ConversionResult.create(command, rate, actor)))
            .flatMap(repository::insertConversion);
    }

    /**
     * Devuelve la operación histórica únicamente al solicitante actual.
     */
    public Mono<ConversionView> getConversion(UUID id, String actor) {
        return repository.findConversion(id, actor)
            .switchIfEmpty(Mono.error(ApiException.missing("CONVERSION_NOT_FOUND", "La conversión no existe.")));
    }

    /**
     * Transfiere un error comprobado del dominio al canal de errores reactivo sin envolverlo.
     */
    private Mono<Void> validatePair(String source, String target) {
        return Mono.fromCallable(() -> {
            Money.validatePair(source, target);
            return Boolean.TRUE;
        }).then();
    }

    /**
     * Crea la excepción estándar para un tipo de cambio inexistente.
     */
    private ApiException missingRate() {
        return ApiException.missing("RATE_NOT_FOUND", "No existe un tipo de cambio para las monedas solicitadas.");
    }

    /**
     * Devuelve una marca de tiempo UTC para la auditoría funcional.
     */
    private OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
