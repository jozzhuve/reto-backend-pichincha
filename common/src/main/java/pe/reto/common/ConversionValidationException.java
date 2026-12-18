package pe.reto.common;

/**
 * Excepción comprobada para las fallas de validación monetaria previstas por el dominio.
 */
public final class ConversionValidationException extends Exception {
    private static final long serialVersionUID = 1L;
    private final String code;

    /**
     * Crea una falla de validación del dominio con un código funcional estable.
     */
    public ConversionValidationException(String code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * Crea una falla de validación del dominio conservando su causa original.
     */
    public ConversionValidationException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    /**
     * Devuelve el código de error funcional.
     */
    public String code() {
        return code;
    }
}
