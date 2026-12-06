package com.orderpulse.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Order lifecycle statuses and allowed state transitions.
 *
 * Allowed transitions:
 *   CREATED    -> PROCESSING, CANCELLED
 *   PROCESSING -> SHIPPED, CANCELLED
 *   SHIPPED    -> DELIVERED
 *   DELIVERED  -> (none, final)
 *   CANCELLED  -> (none, final)
 */
public enum OrderStatus {
    CREATED,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(CREATED, EnumSet.of(PROCESSING, CANCELLED));
        ALLOWED_TRANSITIONS.put(PROCESSING, EnumSet.of(SHIPPED, CANCELLED));
        ALLOWED_TRANSITIONS.put(SHIPPED, EnumSet.of(DELIVERED));
        ALLOWED_TRANSITIONS.put(DELIVERED, Collections.emptySet());
        ALLOWED_TRANSITIONS.put(CANCELLED, Collections.emptySet());
    }

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(this, Collections.emptySet()).contains(target);
    }

    public Set<OrderStatus> allowedNextStatuses() {
        return Collections.unmodifiableSet(ALLOWED_TRANSITIONS.getOrDefault(this, Collections.emptySet()));
    }

    public boolean isFinal() {
        return ALLOWED_TRANSITIONS.getOrDefault(this, Collections.emptySet()).isEmpty();
    }

    public static OrderStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return OrderStatus.valueOf(value.trim().toUpperCase());
    }
}
