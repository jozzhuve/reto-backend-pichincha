package pe.reto.common;

import org.springframework.http.HttpStatus;

/**
 * Excepción no comprobada para conflictos, recursos inexistentes y fallas de integración.
 */
public final class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final HttpStatus status;
    private final String code;

    /**
     * Crea un error de API con estado HTTP explícito y un mensaje público seguro.
     */
    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * Devuelve el estado HTTP correspondiente.
     */
    public HttpStatus status() {
        return status;
    }

    /**
     * Devuelve el código funcional estable.
     */
    public String code() {
        return code;
    }

    /**
     * Asocia un recurso inexistente con HTTP 404.
     */
    public static ApiException missing(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message);
    }
}
