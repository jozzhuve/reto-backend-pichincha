package pe.reto.experience;

import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateRequest;
import pe.reto.common.Contracts.RateValue;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Puerto de salida para operaciones de cambio remotas, sin acceso directo a persistencia.
 */
public interface ExchangeGateway {
    /**
     * Crea un tipo de cambio para un par en una dirección.
     */
    Mono<RateView> createRate(RateRequest request, String actor);

    /**
     * Consulta el tipo de cambio vigente del par en esa dirección.
     */
    Mono<RateView> getRate(String source, String target, String actor);

    /**
     * Actualiza el tipo de cambio vigente del par.
     */
    Mono<RateView> updateRate(String source, String target, RateValue request, String actor);

    /**
     * Calcula y registra una conversión con auditoría.
     */
    Mono<ConversionView> convert(ConversionCommand command, String actor);

    /**
     * Consulta una conversión perteneciente al solicitante.
     */
    Mono<ConversionView> conversion(UUID id, String actor);
}
