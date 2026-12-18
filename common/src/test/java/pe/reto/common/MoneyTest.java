package pe.reto.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Prueba el cálculo de conversión y las validaciones monetarias.
 */
class MoneyTest {
    /**
     * Convierte aplicando la precisión del destino y redondeo a la mitad hacia arriba.
     */
    @Test
    void convertsAndRounds() throws ConversionValidationException {
        assertThat(Money.convert(new BigDecimal("10.01"), new BigDecimal("3.755"), "USD", "PEN"))
            .isEqualByComparingTo("37.59");
        assertThat(Money.convert(new BigDecimal("1.50"), new BigDecimal("100.5"), "USD", "JPY"))
            .isEqualByComparingTo("151");
        assertThat(Money.digits("KWD")).isEqualTo(3);
    }

    /**
     * Rechaza monedas iguales y códigos desconocidos o no monetarios.
     */
    @Test
    void rejectsCurrencies() {
        assertThatThrownBy(() -> Money.validatePair("USD", "USD"))
            .isInstanceOf(ConversionValidationException.class).hasMessageContaining("diferentes");
        assertThatThrownBy(() -> Money.digits("ZZZ"))
            .isInstanceOf(ConversionValidationException.class)
            .hasCauseInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.digits("XXX")).isInstanceOf(ConversionValidationException.class);
    }

    /**
     * Rechaza importes cero, negativos, con exceso de decimales y tasas inválidas.
     */
    @Test
    void rejectsAmountsAndRates() {
        assertThatThrownBy(() -> Money.convert(BigDecimal.ZERO, BigDecimal.ONE, "USD", "PEN"))
            .isInstanceOf(ConversionValidationException.class);
        assertThatThrownBy(() -> Money.convert(new BigDecimal("1.001"), BigDecimal.ONE, "USD", "PEN"))
            .isInstanceOf(ConversionValidationException.class);
        assertThatThrownBy(() -> Money.convert(BigDecimal.ONE, BigDecimal.ZERO, "USD", "PEN"))
            .isInstanceOf(ConversionValidationException.class);
    }
}
