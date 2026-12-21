package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Order;
import com.ynshb.ecom.entity.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Data access for {@link Order}, the aggregate root of orders, items and payments.
 * Saving an order through this repository also saves its items and payment.
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Loads one order with everything needed to display it: customer, items with their products, and payment.
     *
     * @param id the order id
     * @return the order with its details, or empty if it does not exist
     */
    @EntityGraph(attributePaths = {"customer", "items", "items.product", "payment"})
    Optional<Order> findWithDetailsById(Long id);

    /**
     * Loads one order by its business number, with customer, items with their products, and payment.
     *
     * @param orderNumber the unique order number, e.g. {@code ORD-1A2B3C4D}
     * @return the order with its details, or empty if none has this number
     */
    @EntityGraph(attributePaths = {"customer", "items", "items.product", "payment"})
    Optional<Order> findByOrderNumber(String orderNumber);

    /**
     * Lists the orders of one customer, without their items.
     *
     * @param customerId the customer id
     * @param pageable   page number, size and sort
     * @return one page of the customer's orders
     */
    Page<Order> findByCustomerId(Long customerId, Pageable pageable);

    /**
     * Lists orders in a given status, without their items.
     *
     * @param status   the order status to filter on
     * @param pageable page number, size and sort
     * @return one page of orders in that status
     */
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /**
     * Lists the orders of one customer in a given status, without their items.
     *
     * @param customerId the customer id
     * @param status     the order status to filter on
     * @param pageable   page number, size and sort
     * @return one page of matching orders
     */
    Page<Order> findByCustomerIdAndStatus(Long customerId, OrderStatus status, Pageable pageable);

    /**
     * Checks whether a customer has placed any order.
     *
     * @param customerId the customer id
     * @return {@code true} if the customer has at least one order
     */
    boolean existsByCustomerId(Long customerId);

    /**
     * Checks whether a customer has an order in a given status that contains a product.
     *
     * @param customerId the customer id
     * @param status     the order status to look for
     * @param productId  the product id
     * @return {@code true} if at least one such order exists
     */
    boolean existsByCustomerIdAndStatusAndItemsProductId(Long customerId, OrderStatus status, Long productId);
}
