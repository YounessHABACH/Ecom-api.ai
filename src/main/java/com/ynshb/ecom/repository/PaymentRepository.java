package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Data access for {@link Payment}. Payments are created through {@link OrderRepository} by cascade;
 * this repository serves reads and status updates.
 */
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * Finds the payment of an order.
     *
     * @param orderId the order id
     * @return the payment, or empty if the order has none
     */
    Optional<Payment> findByOrderId(Long orderId);
}
