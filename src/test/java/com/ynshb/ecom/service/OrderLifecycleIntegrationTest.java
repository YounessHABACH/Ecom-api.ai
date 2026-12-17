package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderItemRequest;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentMethod;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the order rules through the real services, SQL and MySQL container.
 * Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@Transactional
@RequiredArgsConstructor
class OrderLifecycleIntegrationTest {

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final EntityManager entityManager;

    private Customer customer;
    private Product mouse;
    private Product keyboard;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Category category = Category.builder().name("Flow " + suffix).slug("flow-" + suffix).build();
        entityManager.persist(category);
        mouse = Product.builder().name("Flow mouse").price(new BigDecimal("24.99")).sku("FLOW-MOU-" + suffix)
                .stockQuantity(10).category(category).build();
        keyboard = Product.builder().name("Flow keyboard").price(new BigDecimal("79.99")).sku("FLOW-KEY-" + suffix)
                .stockQuantity(3).category(category).build();
        customer = Customer.builder().firstName("Flow").lastName("Test").email("flow-" + suffix + "@example.com").build();
        entityManager.persist(mouse);
        entityManager.persist(keyboard);
        entityManager.persist(customer);
        entityManager.flush();
    }

    @Test
    void should_reduceStock_when_orderIsPlaced() {
        // Arrange
        OrderCreateRequest request = orderRequest(2, 3);

        // Act
        OrderResponse order = orderService.placeOrder(request);

        // Assert
        assertThat(order.getOrderNumber()).matches("^ORD-[0-9A-F]{8}$");
        assertThat(order.getTotalAmount()).isEqualByComparingTo("289.95");
        assertThat(stockOf(mouse)).isEqualTo(8);
        assertThat(stockOf(keyboard)).isZero();
    }

    @Test
    void should_rejectOrder_when_secondProductIsShortOfStock() {
        // Arrange
        OrderCreateRequest request = orderRequest(1, 4);

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("requested 4, available 3");
    }

    @Test
    void should_restoreStockAndRefund_when_paidOrderIsCancelled() {
        // Arrange
        OrderResponse placed = orderService.placeOrder(orderRequest(2, 1));
        paymentService.updateStatus(placed.getId(), PaymentStatus.COMPLETED);
        orderService.updateStatus(placed.getId(), OrderStatus.CONFIRMED);

        // Act
        OrderResponse cancelled = orderService.updateStatus(placed.getId(), OrderStatus.CANCELLED);

        // Assert
        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelled.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(stockOf(mouse)).isEqualTo(10);
        assertThat(stockOf(keyboard)).isEqualTo(3);
    }

    @Test
    void should_keepStockReduced_when_orderIsShipped() {
        // Arrange
        OrderResponse placed = orderService.placeOrder(orderRequest(1, 1));
        orderService.updateStatus(placed.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(placed.getId(), OrderStatus.PROCESSING);

        // Act
        orderService.updateStatus(placed.getId(), OrderStatus.SHIPPED);

        // Assert
        assertThat(stockOf(mouse)).isEqualTo(9);
        assertThat(stockOf(keyboard)).isEqualTo(2);
    }

    @Test
    void should_rejectCancellation_when_orderIsShipped() {
        // Arrange
        OrderResponse placed = orderService.placeOrder(orderRequest(1, 1));
        orderService.updateStatus(placed.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(placed.getId(), OrderStatus.PROCESSING);
        orderService.updateStatus(placed.getId(), OrderStatus.SHIPPED);

        // Act & Assert
        assertThatThrownBy(() -> orderService.updateStatus(placed.getId(), OrderStatus.CANCELLED))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(stockOf(mouse)).isEqualTo(9);
    }

    private OrderCreateRequest orderRequest(int mouseQuantity, int keyboardQuantity) {
        return OrderCreateRequest.builder()
                .customerId(customer.getId())
                .shippingAddress("1 Flow Street")
                .paymentMethod(PaymentMethod.DEBIT_CARD)
                .items(List.of(
                        OrderItemRequest.builder().productId(mouse.getId()).quantity(mouseQuantity).build(),
                        OrderItemRequest.builder().productId(keyboard.getId()).quantity(keyboardQuantity).build()))
                .build();
    }

    private int stockOf(Product product) {
        entityManager.flush();
        entityManager.clear();
        return entityManager.find(Product.class, product.getId()).getStockQuantity();
    }
}
