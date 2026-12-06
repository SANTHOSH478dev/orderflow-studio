package com.orderpulse.exception;

/**
 * Base application exception carrying an HTTP status code and a safe,
 * user-facing error message (never exposes stack traces or SQL details).
 */
public class AppException extends RuntimeException {

    private final int httpStatus;

    public AppException(int httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public AppException(int httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
