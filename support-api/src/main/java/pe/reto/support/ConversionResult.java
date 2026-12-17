package pe.reto.support;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import pe.reto.common.Contracts.ConversionCommand;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateView;
import pe.reto.common.ConversionValidationException;
import pe.reto.common.Money;

/** Constructs an immutable, auditable result from the exact rate snapshot. */
final class ConversionResult {
    static final String SUCCESS_CODE = "CONVERSION_SUCCESS";
    static final String SUCCESS_MESSAGE = "Conversión realizada correctamente.";

    /** Prevents instantiation of this utility class. */
    private ConversionResult() {
        // Utility class.
    }

    /** Applies the domain rules and captures the authenticated actor and original exchange rate. */
    static ConversionView create(ConversionCommand command, RateView rate, String actor)
            throws ConversionValidationException {
        BigDecimal converted = Money.convert(command.amount(), rate.rate(), command.sourceCurrency(), command.targetCurrency());
        return new ConversionView(UUID.randomUUID(), command.userId(), command.userName(), actor,
                command.amount(), converted, command.sourceCurrency(), command.targetCurrency(), rate.rate(),
                OffsetDateTime.now(ZoneOffset.UTC), SUCCESS_CODE, SUCCESS_MESSAGE);
    }
}
