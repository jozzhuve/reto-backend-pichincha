package pe.reto.support;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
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

/** Application use cases depend on the persistence port rather than a database implementation. */
@Service
public class ExchangeService {
    private final ExchangePort repository;

    /** Constructs the use cases using an injected persistence port. */
    public ExchangeService(ExchangePort repository) {
        this.repository = repository;
    }

    /** Returns the configured rate or a functional 404. */
    public Mono<RateView> getRate(String source, String target) {
        return validatePair(source, target).then(Mono.defer(() -> repository.findRate(source, target)))
                .switchIfEmpty(Mono.error(missingRate()));
    }

    /** Creates a new pair, reporting a functional conflict for duplicates. */
    public Mono<RateView> createRate(RateRequest request, String actor) {
        return validatePair(request.sourceCurrency(), request.targetCurrency()).then(Mono.defer(() -> {
            var rate = new RateView(request.sourceCurrency(), request.targetCurrency(), request.rate(), actor, now());
            return repository.insertRate(rate).onErrorMap(DuplicateKeyException.class,
                    error -> new ApiException(HttpStatus.CONFLICT, "RATE_EXISTS", "El tipo de cambio ya existe."));
        }));
    }

    /** Updates the rate and the last modification audit. */
    public Mono<RateView> updateRate(String source, String target, RateValue value, String actor) {
        return validatePair(source, target).then(Mono.defer(() ->
                repository.updateRate(new RateView(source, target, value.rate(), actor, now()))))
                .switchIfEmpty(Mono.error(missingRate()));
    }

    /** Persists the result using a single rate snapshot even when rates change concurrently. */
    public Mono<ConversionView> convert(ConversionCommand command, String actor) {
        return getRate(command.sourceCurrency(), command.targetCurrency())
                .flatMap(rate -> Mono.fromCallable(() -> ConversionResult.create(command, rate, actor)))
                .flatMap(repository::insertConversion);
    }

    /** Returns the historical operation for the current actor only. */
    public Mono<ConversionView> getConversion(UUID id, String actor) {
        return repository.findConversion(id, actor)
                .switchIfEmpty(Mono.error(ApiException.missing("CONVERSION_NOT_FOUND", "La conversión no existe.")));
    }

    /** Transfers a checked domain failure to the reactive error channel without wrapping it. */
    private Mono<Void> validatePair(String source, String target) {
        return Mono.fromCallable(() -> {
            Money.validatePair(source, target);
            return Boolean.TRUE;
        }).then();
    }

    /** Creates the standardized missing-rate exception. */
    private ApiException missingRate() {
        return ApiException.missing("RATE_NOT_FOUND", "No existe un tipo de cambio para las monedas solicitadas.");
    }

    /** Returns a UTC timestamp for the functional audit. */
    private OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
