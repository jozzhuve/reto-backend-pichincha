package pe.reto.common;

import org.springframework.http.HttpStatus;

/** Unchecked application exception for conflicts, missing resources and integration failures. */
public final class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final HttpStatus status;
    private final String code;

    /** Creates an API error with an explicit HTTP status and safe public message. */
    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /** Returns the intended HTTP status. */
    public HttpStatus status() {
        return status;
    }

    /** Returns the stable functional code. */
    public String code() {
        return code;
    }

    /** Maps a missing resource to HTTP 404. */
    public static ApiException missing(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message);
    }
}
