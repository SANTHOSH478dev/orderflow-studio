package com.orderpulse.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies every single (from, to) pair in the 5x5 OrderStatus state transition matrix.
 */
class OrderStatusTest {

    private static final Map<OrderStatus, Set<OrderStatus>> EXPECTED_ALLOWED = Map.of(
            OrderStatus.CREATED, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    static Stream<Arguments> allStatusPairs() {
        List<Arguments> args = new ArrayList<>();
        for (OrderStatus from : OrderStatus.values()) {
            for (OrderStatus to : OrderStatus.values()) {
                boolean expected = EXPECTED_ALLOWED.get(from).contains(to);
                args.add(Arguments.of(from, to, expected));
            }
        }
        return args.stream();
    }

    @ParameterizedTest(name = "{0} -> {1} should be allowed={2}")
    @MethodSource("allStatusPairs")
    void testEveryAllowedAndDisallowedTransition(OrderStatus from, OrderStatus to, boolean expectedAllowed) {
        assertEquals(expectedAllowed, from.canTransitionTo(to));
    }

    @Test
    void nullTargetIsNeverAllowed() {
        for (OrderStatus status : OrderStatus.values()) {
            assertFalse(status.canTransitionTo(null));
        }
    }

    @Test
    void finalStatusesAreDeliveredAndCancelled() {
        assertTrue(OrderStatus.DELIVERED.isFinal());
        assertTrue(OrderStatus.CANCELLED.isFinal());
        assertFalse(OrderStatus.CREATED.isFinal());
        assertFalse(OrderStatus.PROCESSING.isFinal());
        assertFalse(OrderStatus.SHIPPED.isFinal());
    }
}
