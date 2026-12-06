package com.orderpulse.exception;

/**
 * Thrown when an authenticated user attempts an action outside their role or ownership (HTTP 403).
 */
public class ForbiddenException extends AppException {
    public ForbiddenException(String message) {
        super(403, message);
    }
}
