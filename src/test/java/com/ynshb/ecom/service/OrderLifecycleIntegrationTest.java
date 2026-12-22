package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderItemRequest;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentMethod;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.testsupport.MySqlTestContainer;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the order business rules through the real services and SQL, on the shared Testcontainers MySQL
 * loaded with {@code db/test-data.sql}. Each test is rolled back.
 */
@SpringBootTest
@Transactional
@ImportTestcontainers(MySqlTestContainer.class)
@ExtendWith(OutputCaptureExtension.class)
@RequiredArgsConstructor
class OrderLifecycleIntegrationTest {

    // Demo data ids, see src/test/resources/db/test-data.sql
    private static final long ALICE_ID = 100L;
    private static final long MOUSE_ID = 100L;           // 10 in stock
    private static final long KEYBOARD_ID = 101L;        // 3 in stock
    private static final long WEBCAM_ID = 102L;          // inactive
    private static final long PENDING_ORDER_ID = 100L;   // 2 x mouse, payment PENDING
    private static final long CONFIRMED_ORDER_ID = 101L; // 1 x keyboard, payment COMPLETED
    private static final long PROCESSING_ORDER_ID = 102L;
    private static final long DELIVERED_ORDER_ID = 104L;
    private static final long CANCELLED_ORDER_ID = 105L;

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final EntityManager entityManager;

    @Test
    void should_reduceStock_when_orderIsPlaced() {
        // Arrange
        OrderCreateRequest request = orderRequest(item(MOUSE_ID, 2), item(KEYBOARD_ID, 3));

        // Act
        OrderResponse order = orderService.placeOrder(request);

        // Assert
        assertThat(order.getOrderNumber()).matches("^ORD-[0-9A-F]{8}$");
        assertThat(order.getTotalAmount()).isEqualByComparingTo("289.95");
        assertThat(stockOf(MOUSE_ID)).isEqualTo(8);
        assertThat(stockOf(KEYBOARD_ID)).isZero();
    }

    @Test
    void should_logRemainingStock_when_orderLeavesFewUnits(CapturedOutput output) {
        // Arrange
        OrderCreateRequest request = orderRequest(item(MOUSE_ID, 2));

        // Act
        orderService.placeOrder(request);

        // Assert
        assertThat(output).contains("Low stock alert: Test Mouse has 8 units left");
    }

    @Test
    void should_rejectOrder_when_stockIsInsufficient() {
        // Arrange
        OrderCreateRequest request = orderRequest(item(MOUSE_ID, 1), item(KEYBOARD_ID, 4));

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Insufficient stock for product TEST-KEY-101: requested 4, available 3");
    }

    @Test
    void should_rejectOrder_when_productIsInactive() {
        // Arrange
        OrderCreateRequest request = orderRequest(item(WEBCAM_ID, 1));

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Product TEST-CAM-102 is not available");
    }

    @Test
    void should_restoreStockAndRefundPayment_when_paidConfirmedOrderIsCancelled() {
        // Arrange
        long orderId = CONFIRMED_ORDER_ID;

        // Act
        OrderResponse cancelled = orderService.updateStatus(orderId, OrderStatus.CANCELLED);

        // Assert
        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelled.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(stockOf(KEYBOARD_ID)).isEqualTo(4);
    }

    @Test
    void should_restoreStockAndKeepPaymentPending_when_unpaidOrderIsCancelled() {
        // Arrange
        long orderId = PENDING_ORDER_ID;

        // Act
        OrderResponse cancelled = orderService.updateStatus(orderId, OrderStatus.CANCELLED);

        // Assert
        assertThat(cancelled.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(stockOf(MOUSE_ID)).isEqualTo(12);
    }

    @Test
    void should_keepStockReduced_when_orderIsShipped() {
        // Arrange
        long orderId = PROCESSING_ORDER_ID;

        // Act
        OrderResponse shipped = orderService.updateStatus(orderId, OrderStatus.SHIPPED);

        // Assert
        assertThat(shipped.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(stockOf(MOUSE_ID)).isEqualTo(10);
    }

    @Test
    void should_rejectCancellation_when_orderIsAlreadyDelivered() {
        // Arrange
        long orderId = DELIVERED_ORDER_ID;

        // Act & Assert
        assertThatThrownBy(() -> orderService.updateStatus(orderId, OrderStatus.CANCELLED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cannot change order ORD-TEST0104 from DELIVERED to CANCELLED");
        assertThat(stockOf(MOUSE_ID)).isEqualTo(10);
    }

    @Test
    void should_rejectCancellation_when_orderIsAlreadyCancelled() {
        // Arrange
        long orderId = CANCELLED_ORDER_ID;

        // Act & Assert
        assertThatThrownBy(() -> orderService.updateStatus(orderId, OrderStatus.CANCELLED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cannot change order ORD-TEST0105 from CANCELLED to CANCELLED");
        assertThat(stockOf(KEYBOARD_ID)).isEqualTo(3);
    }

    @Test
    void should_rejectPaymentChange_when_orderIsCancelled() {
        // Arrange
        long orderId = CANCELLED_ORDER_ID;

        // Act & Assert
        assertThatThrownBy(() -> paymentService.updateStatus(orderId, PaymentStatus.COMPLETED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cancelled");
    }

    private static OrderCreateRequest orderRequest(OrderItemRequest... items) {
        return OrderCreateRequest.builder()
                .customerId(ALICE_ID)
                .shippingAddress("1 Test Street, Testville")
                .paymentMethod(PaymentMethod.DEBIT_CARD)
                .items(List.of(items))
                .build();
    }

    private static OrderItemRequest item(long productId, int quantity) {
        return OrderItemRequest.builder().productId(productId).quantity(quantity).build();
    }

    private int stockOf(long productId) {
        entityManager.flush();
        entityManager.clear();
        return entityManager.find(Product.class, productId).getStockQuantity();
    }
}
