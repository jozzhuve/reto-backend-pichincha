package pe.reto.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/** Pure monetary rules without persistence or HTTP dependencies. */
public final class Money {
    private static final int MAX_FRACTION_DIGITS = 4;

    /** Prevents instantiation of this utility class. */
    private Money() {
        // Utility class.
    }

    /** Validates both ISO 4217 codes and rejects an identical source and target. */
    public static void validatePair(String source, String target) throws ConversionValidationException {
        digits(source);
        digits(target);
        if (source.equals(target)) {
            throw new ConversionValidationException("INVALID_PAIR", "Las monedas deben ser diferentes.");
        }
    }

    /** Returns the supported ISO 4217 fractional precision. */
    public static int digits(String code) throws ConversionValidationException {
        try {
            int fraction = Currency.getInstance(code).getDefaultFractionDigits();
            if (fraction >= 0 && fraction <= MAX_FRACTION_DIGITS) {
                return fraction;
            }
        } catch (IllegalArgumentException invalid) {
            throw new ConversionValidationException("INVALID_CURRENCY", "La moneda no es válida.", invalid);
        }
        throw new ConversionValidationException("INVALID_CURRENCY", "La moneda no está soportada.");
    }

    /** Validates source precision and computes the rounded destination amount. */
    public static BigDecimal convert(BigDecimal amount, BigDecimal rate, String source, String target)
            throws ConversionValidationException {
        validatePair(source, target);
        if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > digits(source)) {
            throw new ConversionValidationException("INVALID_AMOUNT", "El monto o su precisión no son válidos.");
        }
        if (rate.signum() <= 0) {
            throw new ConversionValidationException("INVALID_RATE", "El tipo de cambio debe ser positivo.");
        }
        return amount.multiply(rate).setScale(digits(target), RoundingMode.HALF_UP);
    }
}
