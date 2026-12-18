package pe.reto.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/**
 * Reglas monetarias independientes de la persistencia y de HTTP.
 */
public final class Money {
    private static final int MAX_FRACTION_DIGITS = 4;

    /**
     * Impide instanciar esta clase de utilidad.
     */
    private Money() {
        // Clase de utilidad.
    }

    /**
     * Valida ambos códigos ISO 4217 y rechaza pares con la misma moneda de origen y destino.
     */
    public static void validatePair(String source, String target) throws ConversionValidationException {
        digits(source);
        digits(target);
        if (source.equals(target)) {
            throw new ConversionValidationException("INVALID_PAIR", "Las monedas deben ser diferentes.");
        }
    }

    /**
     * Devuelve la cantidad de decimales admitida por ISO 4217.
     */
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

    /**
     * Valida la precisión del importe de origen y calcula el resultado redondeado en la moneda de destino.
     */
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
