package pe.reto.common;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Contratos REST inmutables intercambiados entre las dos aplicaciones.
 */
public final class Contracts {
    /**
     * Formato ISO 4217 de monedas compartido por los contratos REST.
     */
    public static final String CURRENCY_PATTERN = "[A-Z]{3}";

    /**
     * Impide instanciar esta clase de utilidad.
     */
    private Contracts() {
        // Contenedor de contratos.
    }

    /**
     * Solicitud pública de conversión; la identidad del solicitante se obtiene del JWT, nunca del DTO.
     */
    public record ConversionRequest(@NotNull @Positive Long userId,
                                    @NotNull @Positive @Digits(integer = 12, fraction = 4) BigDecimal amount,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String sourceCurrency,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String targetCurrency) {
    }

    /**
     * Datos validados del usuario que se envían a Soporte mediante un JWT interno.
     */
    public record ConversionCommand(@NotNull @Positive Long userId,
                                    @NotBlank @Size(max = 200) String userName,
                                    @NotNull @Positive @Digits(integer = 12, fraction = 4) BigDecimal amount,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String sourceCurrency,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String targetCurrency) {
    }

    /**
     * Nuevo tipo de cambio para un par de monedas en una dirección.
     */
    public record RateRequest(@NotBlank @Pattern(regexp = CURRENCY_PATTERN) String sourceCurrency,
                              @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String targetCurrency,
                              @NotNull @Positive @Digits(integer = 8, fraction = 8) BigDecimal rate) {
    }

    /**
     * Nuevo valor para un par de monedas existente.
     */
    public record RateValue(@NotNull @Positive @Digits(integer = 8, fraction = 8) BigDecimal rate) {
    }

    /**
     * Tipo de cambio vigente y auditoría de su última modificación.
     */
    public record RateView(String sourceCurrency, String targetCurrency, BigDecimal rate,
                           String updatedBy, OffsetDateTime updatedAt) {
    }

    /**
     * Registro histórico inmutable con el resultado funcional y los datos de auditoría.
     */
    public record ConversionView(UUID id, Long userId, String userName, String requestedBy,
                                 BigDecimal amount, BigDecimal convertedAmount, String sourceCurrency,
                                 String targetCurrency, BigDecimal exchangeRate, OffsetDateTime createdAt,
                                 String code, String message) {
    }

    /**
     * Estructura estable de los errores funcionales.
     */
    public record ApiError(String code, String message) {
    }
}
