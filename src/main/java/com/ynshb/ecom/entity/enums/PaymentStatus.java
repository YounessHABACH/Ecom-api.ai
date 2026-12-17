package com.ynshb.ecom.entity.enums;

import java.util.Set;

/**
 * Processing states of a payment. Stored by name in {@code payments.payment_status}.
 * <p>
 * A pending payment is settled as COMPLETED or FAILED. A completed payment becomes REFUNDED
 * only when its order is cancelled. FAILED and REFUNDED are final.
 */
public enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED,
    REFUNDED;

    /**
     * Returns the statuses this status may move to.
     *
     * @return the allowed next statuses; empty for final statuses
     */
    public Set<PaymentStatus> allowedTransitions() {
        return switch (this) {
            case PENDING -> Set.of(COMPLETED, FAILED);
            case COMPLETED -> Set.of(REFUNDED);
            case FAILED, REFUNDED -> Set.of();
        };
    }

    /**
     * Checks whether this status may move to the given one.
     *
     * @param target the requested next status
     * @return {@code true} if the transition is allowed
     */
    public boolean canTransitionTo(PaymentStatus target) {
        return allowedTransitions().contains(target);
    }
}
