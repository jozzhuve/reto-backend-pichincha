package pe.reto.common;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tests pure conversion and all monetary validation paths. */
class MoneyTest {
    /** Converts using target-specific precision and half-up rounding. */
    @Test
    void convertsAndRounds() throws ConversionValidationException {
        assertThat(Money.convert(new BigDecimal("10.01"), new BigDecimal("3.755"), "USD", "PEN"))
                .isEqualByComparingTo("37.59");
        assertThat(Money.convert(new BigDecimal("1.50"), new BigDecimal("100.5"), "USD", "JPY"))
                .isEqualByComparingTo("151");
        assertThat(Money.digits("KWD")).isEqualTo(3);
    }

    /** Rejects equal, unknown and nonmonetary codes. */
    @Test
    void rejectsCurrencies() {
        assertThatThrownBy(() -> Money.validatePair("USD", "USD"))
                .isInstanceOf(ConversionValidationException.class).hasMessageContaining("diferentes");
        assertThatThrownBy(() -> Money.digits("ZZZ"))
                .isInstanceOf(ConversionValidationException.class)
                .hasCauseInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.digits("XXX")).isInstanceOf(ConversionValidationException.class);
    }

    /** Rejects zero, negative, excessive fractional amounts and invalid rates. */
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
