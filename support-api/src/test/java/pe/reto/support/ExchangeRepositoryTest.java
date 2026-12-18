package pe.reto.support;

import io.r2dbc.spi.Row;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * Verifica el tratamiento de datos inconsistentes al reconstruir una conversión.
 */
class ExchangeRepositoryTest {
    /**
     * Rechaza una fila sin identificador antes de construir el UUID.
     */
    @Test
    void rejectsMissingConversionId() {
        Row row = mock(Row.class);
        assertThatThrownBy(() -> ExchangeRepository.conversion(row))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("La conversión persistida no tiene identificador.");
    }
}
