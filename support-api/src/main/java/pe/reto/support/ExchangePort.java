package pe.reto.support;

import java.util.UUID;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

/** Outbound persistence port for rate administration and immutable conversion records. */
public interface ExchangePort {
    /** Finds the current rate for a directed currency pair. */
    Mono<RateView> findRate(String source, String target);

    /** Inserts a new rate or signals a duplicate. */
    Mono<RateView> insertRate(RateView rate);

    /** Replaces an existing rate, returning empty when absent. */
    Mono<RateView> updateRate(RateView rate);

    /** Persists the monetary result and functional audit atomically in one row. */
    Mono<ConversionView> insertConversion(ConversionView conversion);

    /** Retrieves a historical conversion owned by the authenticated actor. */
    Mono<ConversionView> findConversion(UUID id, String actor);
}
