package pe.reto.experience;

import java.util.UUID;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateRequest;
import pe.reto.common.Contracts.RateValue;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

/** Outbound port for remote exchange operations; never accesses persistence directly. */
public interface ExchangeGateway {
    /** Creates a new directed rate. */
    Mono<RateView> createRate(RateRequest request, String actor);

    /** Retrieves the current directed rate. */
    Mono<RateView> getRate(String source, String target, String actor);

    /** Updates the current directed rate. */
    Mono<RateView> updateRate(String source, String target, RateValue request, String actor);

    /** Calculates and stores an audited conversion. */
    Mono<ConversionView> convert(ConversionCommand command, String actor);

    /** Retrieves an actor-owned conversion. */
    Mono<ConversionView> conversion(UUID id, String actor);
}
