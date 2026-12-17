package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.PaymentResponse;
import com.ynshb.ecom.entity.enums.PaymentStatus;

/**
 * Use cases for order payments.
 */
public interface PaymentService {

    /**
     * Gets the payment of an order.
     *
     * @param orderId the order id
     * @return the payment
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if the order has no payment
     */
    PaymentResponse getByOrderId(Long orderId);

    /**
     * Settles a pending payment as COMPLETED or FAILED. Refunds happen only by cancelling the order.
     *
     * @param orderId the order id
     * @param target  COMPLETED or FAILED
     * @return the updated payment
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if the order has no payment
     * @throws com.ynshb.ecom.exception.BusinessRuleException     if the transition is not allowed or the order is cancelled
     */
    PaymentResponse updateStatus(Long orderId, PaymentStatus target);
}
