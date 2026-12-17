package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Data access for {@link Customer}.
 */
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /**
     * Finds a customer by email address.
     *
     * @param email the unique email address
     * @return the customer, or empty if none has this email
     */
    Optional<Customer> findByEmail(String email);

    /**
     * Checks whether an email address is already registered.
     *
     * @param email the email address to check
     * @return {@code true} if a customer with this email exists
     */
    boolean existsByEmail(String email);

    /**
     * Checks whether another customer already uses this email address.
     *
     * @param email the email address to check
     * @param id    the id of the customer being updated, excluded from the check
     * @return {@code true} if a different customer has this email
     */
    boolean existsByEmailAndIdNot(String email, Long id);
}
