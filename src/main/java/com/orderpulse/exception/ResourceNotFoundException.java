package com.orderpulse.exception;

/**
 * Thrown when a requested order or resource does not exist (HTTP 404).
 */
public class ResourceNotFoundException extends AppException {
    public ResourceNotFoundException(String message) {
        super(404, message);
    }
}
