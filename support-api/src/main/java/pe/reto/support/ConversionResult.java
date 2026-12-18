package pe.reto.support;

import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateView;
import pe.reto.common.ConversionValidationException;
import pe.reto.common.Money;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Construye un resultado inmutable y auditable a partir de la tasa exacta aplicada.
 */
final class ConversionResult {
    static final String SUCCESS_CODE = "CONVERSION_SUCCESS";
    static final String SUCCESS_MESSAGE = "Conversión realizada correctamente.";

    /**
     * Impide instanciar esta clase de utilidad.
     */
    private ConversionResult() {
        // Clase de utilidad.
    }

    /**
     * Aplica las reglas del dominio y registra al solicitante autenticado y el tipo de cambio original.
     */
    static ConversionView create(ConversionCommand command, RateView rate, String actor)
        throws ConversionValidationException {
        BigDecimal converted = Money.convert(command.amount(), rate.rate(), command.sourceCurrency(), command.targetCurrency());
        return new ConversionView(UUID.randomUUID(), command.userId(), command.userName(), actor,
            command.amount(), converted, command.sourceCurrency(), command.targetCurrency(), rate.rate(),
            OffsetDateTime.now(ZoneOffset.UTC), SUCCESS_CODE, SUCCESS_MESSAGE);
    }
}
