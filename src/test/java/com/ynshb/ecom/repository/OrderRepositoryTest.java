package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.entity.Order;
import com.ynshb.ecom.entity.OrderItem;
import com.ynshb.ecom.entity.Payment;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentMethod;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs against the MySQL container from compose.yaml (start it with {@code docker compose up -d}).
 * Each test runs in a transaction that is rolled back, so no test data is left behind.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@RequiredArgsConstructor
class OrderRepositoryTest {

    private static final String ORDER_NUMBER_PATTERN = "^ORD-[0-9A-F]{8}$";

    // Injected through the constructor: junit-platform.properties sets spring.test.constructor.autowire.mode=all.
    private final OrderRepository orderRepository;
    private final TestEntityManager entityManager;

    private Customer customer;
    private Product mouse;
    private Product keyboard;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Category category = entityManager.persist(Category.builder()
                .name("Test category " + suffix)
                .slug("test-category-" + suffix)
                .build());
        mouse = entityManager.persist(Product.builder()
                .name("Test mouse")
                .price(new BigDecimal("24.99"))
                .sku("TEST-MOU-" + suffix)
                .stockQuantity(10)
                .category(category)
                .build());
        keyboard = entityManager.persist(Product.builder()
                .name("Test keyboard")
                .price(new BigDecimal("79.99"))
                .sku("TEST-KEY-" + suffix)
                .stockQuantity(10)
                .category(category)
                .build());
        customer = entityManager.persist(Customer.builder()
                .firstName("Test")
                .lastName("Customer")
                .email("test-" + suffix + "@example.com")
                .build());
    }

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
        String presetNumber = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Order order = newOrder();
        order.setOrderNumber(presetNumber);

        // Act
        Order saved = orderRepository.saveAndFlush(order);

        // Assert
        assertThat(saved.getOrderNumber()).isEqualTo(presetNumber);
    }

    @Test
    void should_saveItemsAndPayment_when_orderIsSaved() {
        // Arrange
        Order order = newOrder();
        order.addItem(newItem(mouse, 2, "24.99"));
        order.addItem(newItem(keyboard, 1, "79.99"));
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
        OrderItem item = newItem(mouse, 3, "24.99");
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
        OrderItem item = newItem(keyboard, 1, "79.99");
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
        OrderItem item = newItem(mouse, 2, "24.99");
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
        OrderItem keptItem = newItem(mouse, 1, "24.99");
        OrderItem removedItem = newItem(keyboard, 1, "79.99");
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
        Order first = orderRepository.saveAndFlush(newOrder());
        Order duplicate = newOrder();
        duplicate.setOrderNumber(first.getOrderNumber());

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

    @Test
    void should_returnEmpty_when_orderNumberDoesNotExist() {
        // Arrange
        String unknownNumber = "ORD-NOTFOUND";

        // Act & Assert
        assertThat(orderRepository.findByOrderNumber(unknownNumber)).isEmpty();
    }

    private Order newOrder() {
        return Order.builder()
                .customer(customer)
                .shippingAddress("1 Test Street, Testville")
                .build();
    }

    private OrderItem newItem(Product product, int quantity, String unitPrice) {
        return OrderItem.builder()
                .product(product)
                .quantity(quantity)
                .unitPrice(new BigDecimal(unitPrice))
                .build();
    }
}
