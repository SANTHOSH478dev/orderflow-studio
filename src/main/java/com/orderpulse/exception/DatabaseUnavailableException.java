package com.orderpulse.exception;

/**
 * Thrown when the database connection pool or MySQL server is unreachable (HTTP 503).
 */
public class DatabaseUnavailableException extends AppException {
    public DatabaseUnavailableException(String message, Throwable cause) {
        super(503, message, cause);
    }
}
