package pe.reto.common;

/** Checked exception for expected monetary validation failures in the domain. */
public final class ConversionValidationException extends Exception {
    private static final long serialVersionUID = 1L;
    private final String code;

    /** Creates a domain validation failure with a stable functional code. */
    public ConversionValidationException(String code, String message) {
        super(message);
        this.code = code;
    }

    /** Creates a domain validation failure while retaining the original cause. */
    public ConversionValidationException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    /** Returns the functional error code. */
    public String code() {
        return code;
    }
}
