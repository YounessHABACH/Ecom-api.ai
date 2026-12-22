package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderItemRequest;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.entity.Order;
import com.ynshb.ecom.entity.OrderItem;
import com.ynshb.ecom.entity.Payment;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentMethod;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.OrderMapper;
import com.ynshb.ecom.mapper.OrderMapperImpl;
import com.ynshb.ecom.repository.CustomerRepository;
import com.ynshb.ecom.repository.OrderRepository;
import com.ynshb.ecom.service.StockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private StockService stockService;
    @Spy
    private OrderMapper orderMapper = new OrderMapperImpl();
    @InjectMocks
    private OrderServiceImpl orderService;

    private final Customer customer = Customer.builder().id(1L).firstName("Jane").lastName("Doe").email("jane@example.com").build();
    private final Product mouse = product(11L, "24.99");
    private final Product keyboard = product(12L, "79.99");

    @Test
    void should_reserveStockAndCreatePendingPayment_when_orderIsPlaced() {
        // Arrange
        OrderCreateRequest request = orderRequest(item(11L, 2), item(12L, 1));
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(stockService.reserve(anyMap())).thenReturn(Map.of(11L, mouse, 12L, keyboard));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        OrderResponse response = orderService.placeOrder(request);

        // Assert
        verify(stockService).reserve(Map.of(11L, 2, 12L, 1));
        assertThat(response.getTotalAmount()).isEqualByComparingTo("129.97");
        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.getItems())
                .extracting("productId", "quantity", "unitPrice", "subtotal")
                .containsExactly(
                        tuple(11L, 2, new BigDecimal("24.99"), new BigDecimal("49.98")),
                        tuple(12L, 1, new BigDecimal("79.99"), new BigDecimal("79.99")));
        assertThat(response.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(response.getPayment().getAmount()).isEqualByComparingTo("129.97");
    }

    @Test
    void should_warnAndStillPlaceOrder_when_remainingStockIsBelowTen(CapturedOutput output) {
        // Arrange
        mouse.setStockQuantity(9);
        keyboard.setStockQuantity(10);
        OrderCreateRequest request = orderRequest(item(11L, 2), item(12L, 1));
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(stockService.reserve(anyMap())).thenReturn(Map.of(11L, mouse, 12L, keyboard));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        OrderResponse response = orderService.placeOrder(request);

        // Assert
        assertThat(response.getItems()).hasSize(2);
        assertThat(output).containsPattern("WARN.*Low stock alert: Product 11 has 9 units left")
                .doesNotContain("Low stock alert: Product 12");
    }

    @Test
    void should_throwResourceNotFound_when_customerDoesNotExist() {
        // Arrange
        OrderCreateRequest request = orderRequest(item(11L, 1));
        when(customerRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer");
        verifyNoInteractions(stockService);
    }

    @Test
    void should_throwBusinessRule_when_productAppearsOnTwoLines() {
        // Arrange
        OrderCreateRequest request = orderRequest(item(11L, 1), item(11L, 2));

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("more than one line");
        verifyNoInteractions(stockService, orderRepository);
    }

    @Test
    void should_notSaveOrder_when_stockCannotBeReserved() {
        // Arrange
        OrderCreateRequest request = orderRequest(item(11L, 500));
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(stockService.reserve(anyMap())).thenThrow(new BusinessRuleException("Insufficient stock"));

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(BusinessRuleException.class);
        verify(orderRepository, never()).save(any());
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"PENDING, CONFIRMED", "CONFIRMED, PROCESSING", "PROCESSING, SHIPPED", "SHIPPED, DELIVERED"})
    void should_changeStatus_when_transitionIsAllowed(OrderStatus from, OrderStatus to) {
        // Arrange
        Order order = orderIn(from, PaymentStatus.PENDING);
        when(orderRepository.findWithDetailsById(5L)).thenReturn(Optional.of(order));

        // Act
        OrderResponse response = orderService.updateStatus(5L, to);

        // Assert
        assertThat(response.getStatus()).isEqualTo(to);
        verifyNoInteractions(stockService);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"PENDING, SHIPPED", "SHIPPED, CANCELLED", "DELIVERED, CANCELLED", "CANCELLED, CANCELLED",
            "CANCELLED, PENDING", "REFUNDED, CONFIRMED"})
    void should_throwBusinessRule_when_transitionIsNotAllowed(OrderStatus from, OrderStatus to) {
        // Arrange
        Order order = orderIn(from, PaymentStatus.PENDING);
        when(orderRepository.findWithDetailsById(5L)).thenReturn(Optional.of(order));

        // Act & Assert
        assertThatThrownBy(() -> orderService.updateStatus(5L, to))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("from %s to %s".formatted(from, to));
        assertThat(order.getStatus()).isEqualTo(from);
        verifyNoInteractions(stockService);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PENDING", "CONFIRMED", "PROCESSING"})
    void should_restoreStockAndRefundPayment_when_orderWithCompletedPaymentIsCancelled(OrderStatus from) {
        // Arrange
        Order order = orderIn(from, PaymentStatus.COMPLETED);
        when(orderRepository.findWithDetailsById(5L)).thenReturn(Optional.of(order));

        // Act
        OrderResponse response = orderService.updateStatus(5L, OrderStatus.CANCELLED);

        // Assert
        verify(stockService).release(Map.of(11L, 2, 12L, 1));
        assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(response.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void should_restoreStockAndKeepPaymentStatus_when_orderWithPendingPaymentIsCancelled() {
        // Arrange
        Order order = orderIn(OrderStatus.PENDING, PaymentStatus.PENDING);
        when(orderRepository.findWithDetailsById(5L)).thenReturn(Optional.of(order));

        // Act
        OrderResponse response = orderService.updateStatus(5L, OrderStatus.CANCELLED);

        // Assert
        verify(stockService).release(Map.of(11L, 2, 12L, 1));
        assertThat(response.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void should_throwResourceNotFound_when_orderDoesNotExist() {
        // Arrange
        when(orderRepository.findWithDetailsById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> orderService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Order with id 99 was not found");
    }

    @Test
    void should_filterByCustomerAndStatus_when_bothFiltersAreGiven() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 20);
        Page<Order> page = new PageImpl<>(List.of(orderIn(OrderStatus.SHIPPED, PaymentStatus.COMPLETED)), pageable, 1);
        when(orderRepository.findByCustomerIdAndStatus(1L, OrderStatus.SHIPPED, pageable)).thenReturn(page);

        // Act
        var result = orderService.list(1L, OrderStatus.SHIPPED, pageable);

        // Assert
        assertThat(result.getContent())
                .singleElement()
                .satisfies(summary -> {
                    assertThat(summary.getCustomerId()).isEqualTo(1L);
                    assertThat(summary.getStatus()).isEqualTo(OrderStatus.SHIPPED);
                });
    }

    private Order orderIn(OrderStatus status, PaymentStatus paymentStatus) {
        Order order = Order.builder()
                .id(5L)
                .orderNumber("ORD-TEST0001")
                .customer(customer)
                .status(status)
                .shippingAddress("1 Test Street")
                .build();
        order.addItem(OrderItem.builder().id(1L).product(mouse).quantity(2).unitPrice(mouse.getPrice()).build());
        order.addItem(OrderItem.builder().id(2L).product(keyboard).quantity(1).unitPrice(keyboard.getPrice()).build());
        order.recalculateTotal();
        order.assignPayment(Payment.builder()
                .id(9L)
                .paymentMethod(PaymentMethod.UPI)
                .paymentStatus(paymentStatus)
                .amount(order.getTotalAmount())
                .build());
        return order;
    }

    private static OrderCreateRequest orderRequest(OrderItemRequest... items) {
        return OrderCreateRequest.builder()
                .customerId(1L)
                .shippingAddress("1 Test Street")
                .paymentMethod(PaymentMethod.CREDIT_CARD)
                .items(List.of(items))
                .build();
    }

    private static OrderItemRequest item(Long productId, int quantity) {
        return OrderItemRequest.builder().productId(productId).quantity(quantity).build();
    }

    private static Product product(Long id, String price) {
        return Product.builder()
                .id(id)
                .name("Product " + id)
                .sku("SKU-" + id)
                .price(new BigDecimal(price))
                .stockQuantity(10)
                .category(Category.builder().id(1L).name("Electronics").build())
                .build();
    }
}
