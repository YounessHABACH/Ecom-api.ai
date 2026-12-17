package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.dto.OrderSummaryResponse;
import com.ynshb.ecom.entity.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Use cases for orders: placing them and moving them through their lifecycle.
 */
public interface OrderService {

    /**
     * Places an order: reserves stock for every item, prices items at the current product price,
     * and creates a PENDING payment for the total.
     *
     * @param request the customer, shipping data, payment method and items
     * @return the placed order with its generated number
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if the customer or a product does not exist
     * @throws com.ynshb.ecom.exception.BusinessRuleException     if a product is listed twice, inactive or short of stock
     */
    OrderResponse placeOrder(OrderCreateRequest request);

    /**
     * Gets one order with its items and payment.
     *
     * @param id the order id
     * @return the order
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if it does not exist
     */
    OrderResponse getById(Long id);

    /**
     * Lists orders, optionally for one customer and/or in one status.
     *
     * @param customerId the customer to filter on, or {@code null}
     * @param status     the status to filter on, or {@code null}
     * @param pageable   page number, size and sort
     * @return one page of order summaries
     */
    Page<OrderSummaryResponse> list(Long customerId, OrderStatus status, Pageable pageable);

    /**
     * Moves an order to a new status. Cancelling restores stock for every item and refunds a completed payment.
     *
     * @param id     the order id
     * @param target the requested status
     * @return the updated order
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if the order does not exist
     * @throws com.ynshb.ecom.exception.BusinessRuleException     if the transition is not allowed
     */
    OrderResponse updateStatus(Long id, OrderStatus target);
}
