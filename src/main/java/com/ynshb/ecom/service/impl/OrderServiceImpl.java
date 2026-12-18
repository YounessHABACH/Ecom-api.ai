package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderItemRequest;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.dto.OrderSummaryResponse;
import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.entity.Order;
import com.ynshb.ecom.entity.OrderItem;
import com.ynshb.ecom.entity.Payment;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.OrderMapper;
import com.ynshb.ecom.repository.CustomerRepository;
import com.ynshb.ecom.repository.OrderRepository;
import com.ynshb.ecom.service.OrderService;
import com.ynshb.ecom.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Places orders and applies the order lifecycle rules.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private static final int LOW_STOCK_THRESHOLD = 10;

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final StockService stockService;
    private final OrderMapper orderMapper;

    /**
     * {@inheritDoc}
     * <p>
     * Stock is taken now, at placement, not at shipment.
     */
    @Override
    @Transactional
    public OrderResponse placeOrder(OrderCreateRequest request) {
        Map<Long, Integer> quantitiesByProductId = quantitiesByProductId(request.getItems());
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", request.getCustomerId()));
        Map<Long, Product> products = stockService.reserve(quantitiesByProductId);
        warnAboutLowStock(products.values());

        Order order = orderMapper.toEntity(request);
        order.setCustomer(customer);
        quantitiesByProductId.forEach((productId, quantity) -> {
            Product product = products.get(productId);
            order.addItem(OrderItem.builder()
                    .product(product)
                    .quantity(quantity)
                    .unitPrice(product.getPrice())
                    .build());
        });
        order.recalculateTotal();
        order.assignPayment(Payment.builder()
                .paymentMethod(request.getPaymentMethod())
                .amount(order.getTotalAmount())
                .build());

        Order saved = orderRepository.save(order);
        log.info("Order {} placed with {} item(s), total {}",
                saved.getOrderNumber(), saved.getItems().size(), saved.getTotalAmount());
        return orderMapper.toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OrderResponse getById(Long id) {
        return orderMapper.toResponse(findOrderWithDetails(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<OrderSummaryResponse> list(Long customerId, OrderStatus status, Pageable pageable) {
        Page<Order> orders;
        if (customerId != null && status != null) {
            orders = orderRepository.findByCustomerIdAndStatus(customerId, status, pageable);
        } else if (customerId != null) {
            orders = orderRepository.findByCustomerId(customerId, pageable);
        } else if (status != null) {
            orders = orderRepository.findByStatus(status, pageable);
        } else {
            orders = orderRepository.findAll(pageable);
        }
        return orders.map(orderMapper::toSummary);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus target) {
        Order order = findOrderWithDetails(id);
        OrderStatus current = order.getStatus();
        if (!current.canTransitionTo(target)) {
            throw new BusinessRuleException("Cannot change order %s from %s to %s"
                    .formatted(order.getOrderNumber(), current, target));
        }
        if (target == OrderStatus.CANCELLED) {
            cancel(order);
        }
        order.setStatus(target);
        log.info("Order {} moved from {} to {}", order.getOrderNumber(), current, target);
        return orderMapper.toResponse(order);
    }

    /**
     * Logs a warning for every product with fewer than {@value #LOW_STOCK_THRESHOLD} units left. Never blocks the order.
     *
     * @param products the ordered products, with their stock already reduced
     */
    private static void warnAboutLowStock(Collection<Product> products) {
        products.stream()
                .filter(product -> product.getStockQuantity() < LOW_STOCK_THRESHOLD)
                .forEach(product -> log.warn("Low stock alert: {} has {} units left",
                        product.getName(), product.getStockQuantity()));
    }

    /**
     * Restores stock for every item and refunds the payment if it was completed.
     *
     * @param order the order being cancelled, with items and payment loaded
     */
    private void cancel(Order order) {
        Map<Long, Integer> quantitiesByProductId = order.getItems().stream()
                .collect(Collectors.toMap(item -> item.getProduct().getId(), OrderItem::getQuantity, Integer::sum));
        stockService.release(quantitiesByProductId);

        Payment payment = order.getPayment();
        if (payment != null && payment.getPaymentStatus() == PaymentStatus.COMPLETED) {
            payment.setPaymentStatus(PaymentStatus.REFUNDED);
            log.info("Payment of order {} refunded", order.getOrderNumber());
        }
    }

    /**
     * Turns the requested lines into quantities per product, keeping request order.
     *
     * @param items the requested lines
     * @return quantity per product id
     * @throws BusinessRuleException if a product appears on more than one line
     */
    private static Map<Long, Integer> quantitiesByProductId(List<OrderItemRequest> items) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest item : items) {
            if (quantities.putIfAbsent(item.getProductId(), item.getQuantity()) != null) {
                throw new BusinessRuleException("Product %d appears on more than one line; combine them into one"
                        .formatted(item.getProductId()));
            }
        }
        return quantities;
    }

    /**
     * Loads an order with customer, items, products and payment.
     *
     * @param id the order id
     * @return the order
     * @throws ResourceNotFoundException if it does not exist
     */
    private Order findOrderWithDetails(Long id) {
        return orderRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }
}
