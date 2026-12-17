package com.ynshb.ecom.entity.enums;

/**
 * Processing states of a payment. Stored by name in {@code payments.payment_status}.
 */
public enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED,
    REFUNDED
}
