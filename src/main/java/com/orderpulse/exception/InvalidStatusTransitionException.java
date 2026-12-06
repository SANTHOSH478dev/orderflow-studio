package com.orderpulse.exception;

/**
 * Thrown when an order status change violates the OrderStatus state machine (HTTP 409).
 */
public class InvalidStatusTransitionException extends AppException {
    public InvalidStatusTransitionException(String message) {
        super(409, message);
    }
}
