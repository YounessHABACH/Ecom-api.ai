package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.PaymentResponse;
import com.ynshb.ecom.entity.Order;
import com.ynshb.ecom.entity.Payment;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentMethod;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.OrderMapper;
import com.ynshb.ecom.mapper.OrderMapperImpl;
import com.ynshb.ecom.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Spy
    private OrderMapper orderMapper = new OrderMapperImpl();
    @InjectMocks
    private PaymentServiceImpl paymentService;

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"COMPLETED", "FAILED"})
    void should_settlePayment_when_paymentIsPending(PaymentStatus target) {
        // Arrange
        Payment payment = payment(OrderStatus.CONFIRMED, PaymentStatus.PENDING);
        when(paymentRepository.findByOrderId(5L)).thenReturn(Optional.of(payment));

        // Act
        PaymentResponse response = paymentService.updateStatus(5L, target);

        // Assert
        assertThat(response.getPaymentStatus()).isEqualTo(target);
    }

    @Test
    void should_throwBusinessRule_when_refundIsRequestedDirectly() {
        // Arrange
        Payment payment = payment(OrderStatus.CONFIRMED, PaymentStatus.COMPLETED);
        when(paymentRepository.findByOrderId(5L)).thenReturn(Optional.of(payment));

        // Act & Assert
        assertThatThrownBy(() -> paymentService.updateStatus(5L, PaymentStatus.REFUNDED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cancelling the order");
    }

    @Test
    void should_throwBusinessRule_when_orderIsCancelled() {
        // Arrange
        Payment payment = payment(OrderStatus.CANCELLED, PaymentStatus.PENDING);
        when(paymentRepository.findByOrderId(5L)).thenReturn(Optional.of(payment));

        // Act & Assert
        assertThatThrownBy(() -> paymentService.updateStatus(5L, PaymentStatus.COMPLETED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cancelled");
    }

    @Test
    void should_throwBusinessRule_when_paymentIsAlreadySettled() {
        // Arrange
        Payment payment = payment(OrderStatus.CONFIRMED, PaymentStatus.FAILED);
        when(paymentRepository.findByOrderId(5L)).thenReturn(Optional.of(payment));

        // Act & Assert
        assertThatThrownBy(() -> paymentService.updateStatus(5L, PaymentStatus.COMPLETED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("from FAILED to COMPLETED");
    }

    @Test
    void should_throwResourceNotFound_when_orderHasNoPayment() {
        // Arrange
        when(paymentRepository.findByOrderId(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> paymentService.getByOrderId(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private static Payment payment(OrderStatus orderStatus, PaymentStatus paymentStatus) {
        Order order = Order.builder().id(5L).status(orderStatus).build();
        return Payment.builder()
                .id(9L)
                .order(order)
                .paymentMethod(PaymentMethod.WALLET)
                .paymentStatus(paymentStatus)
                .amount(new BigDecimal("10.00"))
                .build();
    }
}
