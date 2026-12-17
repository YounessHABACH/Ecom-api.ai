package com.ynshb.ecom.entity.enums;

/**
 * Lifecycle states of an order. Stored by name in {@code orders.status}.
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    REFUNDED
}
