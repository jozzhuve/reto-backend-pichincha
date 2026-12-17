package pe.reto.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.assertThat;

/** Verifies the stable public errors and concealment of unexpected messages. */
class ApiErrorHandlerTest {
    private final ApiErrorHandler handler = new ApiErrorHandler();

    /** Maps expected errors to the advertised status and code. */
    @Test
    void mapsErrors() {
        var missing = handler.business(ApiException.missing("RATE_NOT_FOUND", "Sin tasa"));
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(missing.getBody().code()).isEqualTo("RATE_NOT_FOUND");
        var checked = handler.monetary(new ConversionValidationException("INVALID_AMOUNT", "Monto inválido"));
        assertThat(checked.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(checked.getBody().code()).isEqualTo("INVALID_AMOUNT");
        assertThat(handler.validation().getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(handler.http(new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED)).getStatusCode())
                .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    }

    /** Does not return internal exception details. */
    @Test
    void hidesUnexpectedDetails() {
        var response = handler.unexpected(new IllegalStateException("internal detail"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().message()).doesNotContain("internal detail");
    }
}
