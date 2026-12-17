package com.ynshb.ecom.entity.enums;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "PENDING, CONFIRMED", "PENDING, CANCELLED",
            "CONFIRMED, PROCESSING", "CONFIRMED, CANCELLED",
            "PROCESSING, SHIPPED", "PROCESSING, CANCELLED",
            "SHIPPED, DELIVERED"
    })
    void should_allowTransition_when_transitionIsInTheLifecycle(OrderStatus from, OrderStatus to) {
        // Arrange
        OrderStatus current = from;

        // Act
        boolean allowed = current.canTransitionTo(to);

        // Assert
        assertThat(allowed).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "PENDING, PROCESSING", "PENDING, SHIPPED", "PENDING, DELIVERED", "PENDING, REFUNDED", "PENDING, PENDING",
            "CONFIRMED, PENDING", "CONFIRMED, SHIPPED",
            "PROCESSING, CONFIRMED", "PROCESSING, DELIVERED",
            "SHIPPED, CANCELLED", "SHIPPED, PROCESSING",
            "DELIVERED, CANCELLED", "DELIVERED, REFUNDED",
            "CANCELLED, PENDING", "CANCELLED, CONFIRMED",
            "REFUNDED, PENDING"
    })
    void should_rejectTransition_when_transitionIsNotInTheLifecycle(OrderStatus from, OrderStatus to) {
        // Arrange
        OrderStatus current = from;

        // Act
        boolean allowed = current.canTransitionTo(to);

        // Assert
        assertThat(allowed).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"DELIVERED", "CANCELLED", "REFUNDED"})
    void should_beFinal_when_statusIsDeliveredCancelledOrRefunded(OrderStatus status) {
        // Arrange
        OrderStatus current = status;

        // Act
        boolean isFinal = current.isFinal();

        // Assert
        assertThat(isFinal).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PENDING", "CONFIRMED", "PROCESSING", "SHIPPED"})
    void should_notBeFinal_when_statusCanStillMove(OrderStatus status) {
        // Arrange
        OrderStatus current = status;

        // Act
        boolean isFinal = current.isFinal();

        // Assert
        assertThat(isFinal).isFalse();
    }
}
