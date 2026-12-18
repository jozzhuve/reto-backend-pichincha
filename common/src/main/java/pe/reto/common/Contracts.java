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

/** Immutable REST contracts exchanged between the two applications. */
public final class Contracts {
    /** ISO 4217 currency-code format shared by the REST contracts. */
    public static final String CURRENCY_PATTERN = "[A-Z]{3}";

    /** Prevents instantiation of this utility class. */
    private Contracts() {
        // Utility container.
    }

    /** Public conversion request; actor identity is obtained from JWT, never from this DTO. */
    public record ConversionRequest(@NotNull @Positive Long userId,
                                    @NotNull @Positive @Digits(integer = 12, fraction = 4) BigDecimal amount,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String sourceCurrency,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String targetCurrency) { }

    /** Validated user information forwarded to support using an internal JWT. */
    public record ConversionCommand(@NotNull @Positive Long userId,
                                    @NotBlank @Size(max = 200) String userName,
                                    @NotNull @Positive @Digits(integer = 12, fraction = 4) BigDecimal amount,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String sourceCurrency,
                                    @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String targetCurrency) { }

    /** New directed exchange rate. */
    public record RateRequest(@NotBlank @Pattern(regexp = CURRENCY_PATTERN) String sourceCurrency,
                              @NotBlank @Pattern(regexp = CURRENCY_PATTERN) String targetCurrency,
                              @NotNull @Positive @Digits(integer = 8, fraction = 8) BigDecimal rate) { }

    /** Replacement rate for an existing currency pair. */
    public record RateValue(@NotNull @Positive @Digits(integer = 8, fraction = 8) BigDecimal rate) { }

    /** Current exchange rate and its last modification audit. */
    public record RateView(String sourceCurrency, String targetCurrency, BigDecimal rate,
                           String updatedBy, OffsetDateTime updatedAt) { }

    /** Immutable historical conversion including functional result and audit data. */
    public record ConversionView(UUID id, Long userId, String userName, String requestedBy,
                                 BigDecimal amount, BigDecimal convertedAmount, String sourceCurrency,
                                 String targetCurrency, BigDecimal exchangeRate, OffsetDateTime createdAt,
                                 String code, String message) { }

    /** Stable functional error envelope. */
    public record ApiError(String code, String message) { }
}
