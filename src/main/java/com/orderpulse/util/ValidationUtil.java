package com.orderpulse.util;

import com.orderpulse.exception.ValidationException;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Server-side input validation helpers.
 * Always validates lengths, formats, and numeric ranges before hitting the database.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String requireValidEmail(String email) {
        String trimmed = requireNonBlank(email, "Email", 150);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Please enter a valid email address.");
        }
        return trimmed.toLowerCase();
    }

    public static String requireValidPassword(String password) {
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        if (password.length() > 72) {
            throw new ValidationException("Password must not exceed 72 characters.");
        }
        return password;
    }

    public static int parsePositiveInt(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        try {
            int val = Integer.parseInt(raw.trim());
            if (val <= 0) {
                throw new ValidationException(fieldName + " must be greater than zero.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid whole number.");
        }
    }

    public static BigDecimal parseNonNegativeAmount(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        try {
            BigDecimal amount = new BigDecimal(raw.trim());
            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException(fieldName + " must be zero or greater.");
            }
            if (amount.scale() > 2) {
                throw new ValidationException(fieldName + " can have at most 2 decimal places.");
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid decimal amount.");
        }
    }

    public static long parsePositiveLong(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        try {
            long val = Long.parseLong(raw.trim());
            if (val <= 0) {
                throw new ValidationException(fieldName + " must be a positive number.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid number.");
        }
    }
}
