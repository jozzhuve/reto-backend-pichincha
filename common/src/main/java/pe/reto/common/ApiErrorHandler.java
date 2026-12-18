package pe.reto.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebInputException;
import pe.reto.common.Contracts.ApiError;

/**
 * Convierte las excepciones comprobadas y no comprobadas en respuestas REST uniformes y seguras.
 */
@RestControllerAdvice
public class ApiErrorHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiErrorHandler.class);

    /**
     * Traduce los errores de aplicación no comprobados.
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> business(ApiException error) {
        return ResponseEntity.status(error.status()).body(new ApiError(error.code(), error.getMessage()));
    }

    /**
     * Traduce los errores monetarios comprobados a HTTP 400.
     */
    @ExceptionHandler(ConversionValidationException.class)
    public ResponseEntity<ApiError> monetary(ConversionValidationException error) {
        return ResponseEntity.badRequest().body(new ApiError(error.code(), error.getMessage()));
    }

    /**
     * Rechaza entradas inválidas sin revelar la implementación interna de las validaciones.
     */
    @ExceptionHandler({WebExchangeBindException.class, ServerWebInputException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ApiError> validation() {
        return ResponseEntity.badRequest().body(new ApiError("INVALID_REQUEST", "Revise los campos y formatos de la solicitud."));
    }

    /**
     * Conserva el estado HTTP establecido por el framework.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> http(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(new ApiError("HTTP_ERROR", "Solicitud no procesada."));
    }

    /**
     * Devuelve un mensaje genérico ante fallas inesperadas sin exponer información sensible.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception error) {
        LOG.error("Unexpected application failure: {}", error.getClass().getSimpleName());
        return ResponseEntity.internalServerError().body(new ApiError("INTERNAL_ERROR", "No fue posible procesar la operación."));
    }
}
