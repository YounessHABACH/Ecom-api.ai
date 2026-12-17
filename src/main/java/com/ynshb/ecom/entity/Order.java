package com.ynshb.ecom.entity;

import com.ynshb.ecom.entity.enums.OrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Customer order, mapped to the {@code orders} table.
 * <p>
 * The order is the aggregate root: saving it cascades to its {@link OrderItem}s and its {@link Payment}.
 * Use {@link #addItem(OrderItem)} and {@link #assignPayment(Payment)} so both sides of each relation stay in sync.
 */
@Entity
@Table(name = "orders")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    private static final String ORDER_NUMBER_PREFIX = "ORD-";
    private static final int ORDER_NUMBER_RANDOM_LENGTH = 8;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, unique = true, length = 20, updatable = false)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // Without VARCHAR, Hibernate expects a native MySQL ENUM column and schema validation fails.
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Builder.Default
    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "shipping_address", nullable = false, columnDefinition = "TEXT")
    private String shippingAddress;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @OneToOne(mappedBy = "order", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private Payment payment;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Adds an item to this order and links the item back to it, so cascading saves the item.
     *
     * @param item the item to add; its {@code order} is set to this order
     */
    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    /**
     * Removes an item from this order; orphan removal deletes it on flush.
     *
     * @param item the item to remove
     */
    public void removeItem(OrderItem item) {
        items.remove(item);
        item.setOrder(null);
    }

    /**
     * Attaches a payment to this order and links the payment back to it, so cascading saves the payment.
     *
     * @param payment the payment to attach; its {@code order} is set to this order
     */
    public void assignPayment(Payment payment) {
        this.payment = payment;
        payment.setOrder(this);
    }

    /**
     * Recalculates every item subtotal and sets the total amount to their sum.
     * Call it after changing items, before the order is saved or its total is read.
     */
    public void recalculateTotal() {
        items.forEach(OrderItem::calculateSubtotal);
        totalAmount = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Generates the order number before the first insert, unless one was already set.
     * Format: {@code ORD-} followed by 8 uppercase characters taken from a random UUID.
     */
    @PrePersist
    void generateOrderNumber() {
        if (orderNumber != null) {
            return;
        }
        String randomPart = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, ORDER_NUMBER_RANDOM_LENGTH)
                .toUpperCase(Locale.ROOT);
        orderNumber = ORDER_NUMBER_PREFIX + randomPart;
    }
}
