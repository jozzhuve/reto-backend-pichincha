package pe.reto.support;

import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Puerto de persistencia para administrar tipos de cambio y registros inmutables de conversión.
 */
public interface ExchangePort {
    /**
     * Busca el tipo de cambio vigente para un par de monedas en una dirección.
     */
    Mono<RateView> findRate(String source, String target);

    /**
     * Inserta un tipo de cambio o informa que ya existe.
     */
    Mono<RateView> insertRate(RateView rate);

    /**
     * Reemplaza un tipo de cambio existente y devuelve un resultado vacío si no existe.
     */
    Mono<RateView> updateRate(RateView rate);

    /**
     * Persiste el resultado monetario y la auditoría funcional de forma atómica en una fila.
     */
    Mono<ConversionView> insertConversion(ConversionView conversion);

    /**
     * Consulta una conversión histórica perteneciente al solicitante autenticado.
     */
    Mono<ConversionView> findConversion(UUID id, String actor);
}
