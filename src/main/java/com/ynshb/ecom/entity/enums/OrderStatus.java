package com.ynshb.ecom.entity.enums;

import java.util.Set;

/**
 * Lifecycle states of an order. Stored by name in {@code orders.status}.
 * <p>
 * Transitions are one-way:
 * <pre>
 * PENDING    → CONFIRMED | CANCELLED
 * CONFIRMED  → PROCESSING | CANCELLED
 * PROCESSING → SHIPPED | CANCELLED
 * SHIPPED    → DELIVERED
 * DELIVERED, CANCELLED, REFUNDED → final
 * </pre>
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    REFUNDED;

    /**
     * Returns the statuses this status may move to.
     *
     * @return the allowed next statuses; empty for final statuses
     */
    public Set<OrderStatus> allowedTransitions() {
        return switch (this) {
            case PENDING -> Set.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> Set.of(PROCESSING, CANCELLED);
            case PROCESSING -> Set.of(SHIPPED, CANCELLED);
            case SHIPPED -> Set.of(DELIVERED);
            case DELIVERED, CANCELLED, REFUNDED -> Set.of();
        };
    }

    /**
     * Checks whether this status may move to the given one.
     *
     * @param target the requested next status
     * @return {@code true} if the transition is allowed
     */
    public boolean canTransitionTo(OrderStatus target) {
        return allowedTransitions().contains(target);
    }

    /**
     * Checks whether no further transition is possible from this status.
     *
     * @return {@code true} for DELIVERED, CANCELLED and REFUNDED
     */
    public boolean isFinal() {
        return allowedTransitions().isEmpty();
    }
}
