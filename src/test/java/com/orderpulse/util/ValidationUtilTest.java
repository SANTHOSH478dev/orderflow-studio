package com.orderpulse.util;

import com.orderpulse.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationUtilTest {

    @Test
    void validInputsPass() {
        assertEquals("Alice", ValidationUtil.requireNonBlank("  Alice  ", "Name", 50));
        assertEquals("alice@example.com", ValidationUtil.requireValidEmail("Alice@Example.COM"));
        assertEquals(5, ValidationUtil.parsePositiveInt("5", "Quantity"));
        assertEquals(new BigDecimal("199.99"), ValidationUtil.parseNonNegativeAmount("199.99", "Total"));
    }

    @Test
    void invalidInputsThrowValidationException() {
        assertThrows(ValidationException.class, () -> ValidationUtil.requireNonBlank("   ", "Name", 50));
        assertThrows(ValidationException.class, () -> ValidationUtil.requireValidEmail("bad-email"));
        assertThrows(ValidationException.class, () -> ValidationUtil.requireValidPassword("short"));
        assertThrows(ValidationException.class, () -> ValidationUtil.parsePositiveInt("0", "Quantity"));
        assertThrows(ValidationException.class, () -> ValidationUtil.parsePositiveInt("-2", "Quantity"));
        assertThrows(ValidationException.class, () -> ValidationUtil.parseNonNegativeAmount("-1.00", "Total"));
        assertThrows(ValidationException.class, () -> ValidationUtil.parseNonNegativeAmount("12.345", "Total"));
    }
}
