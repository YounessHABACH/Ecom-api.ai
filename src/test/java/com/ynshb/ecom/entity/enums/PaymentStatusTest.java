package com.ynshb.ecom.entity.enums;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentStatusTest {

    @ParameterizedTest(name = "{0} -> {1} = {2}")
    @CsvSource({
            "PENDING, COMPLETED, true", "PENDING, FAILED, true", "COMPLETED, REFUNDED, true",
            "PENDING, REFUNDED, false", "COMPLETED, FAILED, false", "COMPLETED, PENDING, false",
            "FAILED, COMPLETED, false", "REFUNDED, COMPLETED, false"
    })
    void should_returnExpectedResult_when_checkingTransition(PaymentStatus from, PaymentStatus to, boolean expected) {
        // Arrange
        PaymentStatus current = from;

        // Act
        boolean allowed = current.canTransitionTo(to);

        // Assert
        assertThat(allowed).isEqualTo(expected);
    }
}
