package com.ynshb.ecom.entity.enums;

/**
 * Means of payment for an order. Stored by name in {@code payments.payment_method}.
 */
public enum PaymentMethod {
    CREDIT_CARD,
    DEBIT_CARD,
    UPI,
    NET_BANKING,
    WALLET,
    CASH_ON_DELIVERY
}
