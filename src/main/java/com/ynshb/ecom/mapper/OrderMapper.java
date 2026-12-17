package com.ynshb.ecom.mapper;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderItemResponse;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.dto.OrderSummaryResponse;
import com.ynshb.ecom.dto.PaymentResponse;
import com.ynshb.ecom.entity.Order;
import com.ynshb.ecom.entity.OrderItem;
import com.ynshb.ecom.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * Maps the order aggregate ({@link Order}, {@link OrderItem}, {@link Payment}) to and from its DTOs.
 * Customer, items and payment are resolved and attached by the service.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderMapper {

    /**
     * Creates a new, unsaved order holding the request's shipping address and notes.
     *
     * @param request the validated request
     * @return the order without customer, items, payment or generated values
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderNumber", ignore = true)
    @Mapping(target = "customer", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "items", ignore = true)
    @Mapping(target = "payment", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Order toEntity(OrderCreateRequest request);

    /**
     * Converts an order with its items and payment. Items' products must be loaded.
     *
     * @param order the order
     * @return the full response body
     */
    @Mapping(target = "customerId", source = "customer.id")
    OrderResponse toResponse(Order order);

    /**
     * Converts an order to a list entry, without items or payment.
     *
     * @param order the order
     * @return the summary
     */
    @Mapping(target = "customerId", source = "customer.id")
    OrderSummaryResponse toSummary(Order order);

    /**
     * Converts one order line.
     *
     * @param item the order item; its product must be loaded
     * @return the item response
     */
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "sku", source = "product.sku")
    OrderItemResponse toItemResponse(OrderItem item);

    /**
     * Converts a payment.
     *
     * @param payment the payment
     * @return the payment response
     */
    PaymentResponse toPaymentResponse(Payment payment);
}
