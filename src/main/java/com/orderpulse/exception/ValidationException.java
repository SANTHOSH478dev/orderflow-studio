package com.orderpulse.exception;

/**
 * Thrown when client input fails server-side validation (HTTP 400).
 */
public class ValidationException extends AppException {
    public ValidationException(String message) {
        super(400, message);
    }
}
