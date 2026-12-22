package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.entity.Order;
import com.ynshb.ecom.entity.OrderItem;
import com.ynshb.ecom.entity.Payment;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentMethod;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.testsupport.MySqlTestContainer;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs against the shared Testcontainers MySQL loaded with {@code db/test-data.sql}.
 * Each test is rolled back, so every test starts from the same demo data.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportTestcontainers(MySqlTestContainer.class)
@RequiredArgsConstructor
class OrderRepositoryTest {

    private static final String ORDER_NUMBER_PATTERN = "^ORD-[0-9A-F]{8}$";

    // Demo data ids, see src/test/resources/db/test-data.sql
    private static final long ALICE_ID = 100L;
    private static final long BOB_ID = 101L;
    private static final long MOUSE_ID = 100L;
    private static final long KEYBOARD_ID = 101L;
    private static final long CONFIRMED_ORDER_ID = 101L;

    private final OrderRepository orderRepository;
    private final TestEntityManager entityManager;

    private Customer alice;
    private Product mouse;
    private Product keyboard;

    @BeforeEach
    void setUp() {
        alice = entityManager.find(Customer.class, ALICE_ID);
        mouse = entityManager.find(Product.class, MOUSE_ID);
        keyboard = entityManager.find(Product.class, KEYBOARD_ID);
    }

    // ---- Entity rules -------------------------------------------------------------------------

    @Test
    void should_generateOrderNumber_when_orderIsSaved() {
        // Arrange
        Order order = newOrder();

        // Act
        Order saved = orderRepository.saveAndFlush(order);

        // Assert
        assertThat(saved.getOrderNumber()).matches(ORDER_NUMBER_PATTERN);
    }

    @Test
    void should_generateDifferentOrderNumbers_when_twoOrdersAreSaved() {
        // Arrange
        Order first = newOrder();
        Order second = newOrder();

        // Act
        orderRepository.saveAndFlush(first);
        orderRepository.saveAndFlush(second);

        // Assert
        assertThat(first.getOrderNumber()).isNotEqualTo(second.getOrderNumber());
    }

    @Test
    void should_keepOrderNumber_when_orderNumberIsAlreadySet() {
        // Arrange
        Order order = newOrder();
        order.setOrderNumber("ORD-PRESET01");

        // Act
        Order saved = orderRepository.saveAndFlush(order);

        // Assert
        assertThat(saved.getOrderNumber()).isEqualTo("ORD-PRESET01");
    }

    @Test
    void should_saveItemsAndPayment_when_orderIsSaved() {
        // Arrange
        Order order = newOrder();
        order.addItem(newItem(mouse, 2));
        order.addItem(newItem(keyboard, 1));
        order.assignPayment(Payment.builder()
                .paymentMethod(PaymentMethod.UPI)
                .amount(new BigDecimal("129.97"))
                .build());

        // Act
        Long orderId = orderRepository.saveAndFlush(order).getId();
        entityManager.clear();
        Order reloaded = orderRepository.findWithDetailsById(orderId).orElseThrow();

        // Assert
        assertThat(reloaded.getItems())
                .hasSize(2)
                .allSatisfy(item -> assertThat(item.getId()).isNotNull());
        assertThat(reloaded.getPayment().getId()).isNotNull();
    }

    @Test
    void should_calculateSubtotal_when_orderItemIsSaved() {
        // Arrange
        Order order = newOrder();
        OrderItem item = newItem(mouse, 3);
        order.addItem(item);

        // Act
        orderRepository.saveAndFlush(order);

        // Assert
        assertThat(item.getSubtotal()).isEqualByComparingTo("74.97");
    }

    @Test
    void should_recalculateSubtotal_when_quantityIsUpdated() {
        // Arrange
        Order order = newOrder();
        OrderItem item = newItem(keyboard, 1);
        order.addItem(item);
        orderRepository.saveAndFlush(order);

        // Act
        item.setQuantity(4);
        orderRepository.flush();

        // Assert
        assertThat(item.getSubtotal()).isEqualByComparingTo("319.96");
    }

    @Test
    void should_ignoreCallerSubtotal_when_orderItemIsSaved() {
        // Arrange
        Order order = newOrder();
        OrderItem item = newItem(mouse, 2);
        item.setSubtotal(new BigDecimal("1.00"));
        order.addItem(item);

        // Act
        orderRepository.saveAndFlush(order);

        // Assert
        assertThat(item.getSubtotal()).isEqualByComparingTo("49.98");
    }

    @Test
    void should_storeEnumNames_when_orderAndPaymentAreSaved() {
        // Arrange
        Order order = newOrder();
        order.setStatus(OrderStatus.CONFIRMED);
        order.assignPayment(Payment.builder()
                .paymentMethod(PaymentMethod.CASH_ON_DELIVERY)
                .amount(new BigDecimal("10.00"))
                .build());

        // Act
        Long orderId = orderRepository.saveAndFlush(order).getId();
        Object[] row = (Object[]) entityManager.getEntityManager()
                .createNativeQuery("""
                        SELECT o.status, p.payment_method, p.payment_status
                        FROM orders o JOIN payments p ON p.order_id = o.id
                        WHERE o.id = :id
                        """)
                .setParameter("id", orderId)
                .getSingleResult();

        // Assert
        assertThat(row).containsExactly("CONFIRMED", "CASH_ON_DELIVERY", "PENDING");
    }

    @Test
    void should_deleteItem_when_itemIsRemovedFromOrder() {
        // Arrange
        Order order = newOrder();
        OrderItem keptItem = newItem(mouse, 1);
        OrderItem removedItem = newItem(keyboard, 1);
        order.addItem(keptItem);
        order.addItem(removedItem);
        Long orderId = orderRepository.saveAndFlush(order).getId();

        // Act
        order.removeItem(removedItem);
        orderRepository.flush();
        entityManager.clear();
        Order reloaded = orderRepository.findWithDetailsById(orderId).orElseThrow();

        // Assert
        assertThat(reloaded.getItems())
                .extracting(OrderItem::getId)
                .containsExactly(keptItem.getId());
    }

    @Test
    void should_throwDataIntegrityViolation_when_orderNumberIsDuplicated() {
        // Arrange
        Order duplicate = newOrder();
        duplicate.setOrderNumber("ORD-TEST0100");

        // Act & Assert
        assertThatThrownBy(() -> orderRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void should_throwDataIntegrityViolation_when_itemHasNoUnitPrice() {
        // Arrange
        Order order = newOrder();
        order.addItem(OrderItem.builder().product(mouse).quantity(1).build());

        // Act & Assert
        assertThatThrownBy(() -> orderRepository.saveAndFlush(order))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---- Queries on demo data -----------------------------------------------------------------

    @Test
    void should_loadCustomerItemsProductsAndPayment_when_findingOrderWithDetails() {
        // Arrange
        long orderId = CONFIRMED_ORDER_ID;

        // Act
        Order order = orderRepository.findWithDetailsById(orderId).orElseThrow();

        // Assert
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getCustomer().getEmail()).isEqualTo("alice.buyer@test.example");
        assertThat(order.getItems()).singleElement()
                .satisfies(item -> assertThat(item.getProduct().getSku()).isEqualTo("TEST-KEY-101"));
        assertThat(order.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.COMPLETED);
    }

    @Test
    void should_findOrder_when_orderNumberExists() {
        // Arrange
        String orderNumber = "ORD-TEST0103";

        // Act
        Order order = orderRepository.findByOrderNumber(orderNumber).orElseThrow();

        // Assert
        assertThat(order).extracting(Order::getId, Order::getStatus).containsExactly(103L, OrderStatus.SHIPPED);
    }

    @Test
    void should_returnEmpty_when_orderNumberDoesNotExist() {
        // Arrange
        String unknownNumber = "ORD-NOTFOUND";

        // Act & Assert
        assertThat(orderRepository.findByOrderNumber(unknownNumber)).isEmpty();
    }

    @Test
    void should_returnOnlyMatchingOrders_when_filteringByStatus() {
        // Arrange
        PageRequest firstPage = PageRequest.of(0, 20);

        // Act
        Page<Order> delivered = orderRepository.findByStatus(OrderStatus.DELIVERED, firstPage);

        // Assert
        assertThat(delivered.getContent()).extracting(Order::getId).containsExactly(104L);
    }

    @Test
    void should_returnEveryOrderOfCustomer_when_filteringByCustomer() {
        // Arrange
        PageRequest firstPage = PageRequest.of(0, 20);

        // Act
        Page<Order> aliceOrders = orderRepository.findByCustomerId(ALICE_ID, firstPage);

        // Assert
        assertThat(aliceOrders.getContent()).extracting(Order::getId)
                .containsExactlyInAnyOrder(100L, 101L, 102L, 103L, 104L, 105L);
    }

    @Test
    void should_combineFilters_when_filteringByCustomerAndStatus() {
        // Arrange
        PageRequest firstPage = PageRequest.of(0, 20);

        // Act
        Page<Order> orders = orderRepository.findByCustomerIdAndStatus(ALICE_ID, OrderStatus.CANCELLED, firstPage);

        // Assert
        assertThat(orders.getContent()).extracting(Order::getId).containsExactly(105L);
    }

    @Test
    void should_reportOrders_only_when_customerHasOrdered() {
        // Arrange
        long customerWithOrders = ALICE_ID;
        long customerWithoutOrders = BOB_ID;

        // Act
        boolean aliceHasOrders = orderRepository.existsByCustomerId(customerWithOrders);
        boolean bobHasOrders = orderRepository.existsByCustomerId(customerWithoutOrders);

        // Assert
        assertThat(new boolean[]{aliceHasOrders, bobHasOrders}).containsExactly(true, false);
    }

    @ParameterizedTest(name = "customer {0}, product {1} -> {2}")
    @CsvSource({
            "100, 100, true",   // Alice received the Mouse
            "100, 101, false",  // Alice ordered the Keyboard but never received it
            "101, 100, false"   // Bob never ordered
    })
    void should_findDeliveredProduct_only_when_customerReceivedIt(Long customerId, Long productId, boolean expected) {
        // Arrange
        OrderStatus status = OrderStatus.DELIVERED;

        // Act
        boolean delivered = orderRepository.existsByCustomerIdAndStatusAndItemsProductId(customerId, status, productId);

        // Assert
        assertThat(delivered).isEqualTo(expected);
    }

    private Order newOrder() {
        return Order.builder()
                .customer(alice)
                .shippingAddress("1 Test Street, Testville")
                .build();
    }

    private static OrderItem newItem(Product product, int quantity) {
        return OrderItem.builder()
                .product(product)
                .quantity(quantity)
                .unitPrice(product.getPrice())
                .build();
    }
}
