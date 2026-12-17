package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Data access for {@link Product}. Queries that return products also fetch their category to avoid N+1 selects.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Finds a product by id, with its category.
     *
     * @param id the product id
     * @return the product, or empty if it does not exist
     */
    @Override
    @EntityGraph(attributePaths = "category")
    Optional<Product> findById(Long id);

    /**
     * Lists all products, active or not, with their category.
     *
     * @param pageable page number, size and sort
     * @return one page of products
     */
    @Override
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Pageable pageable);

    /**
     * Atomically removes stock from an active product, only if enough is left.
     * The row stays locked until the transaction ends, so concurrent orders cannot oversell.
     *
     * @param id       the product id
     * @param quantity the quantity to remove, greater than zero
     * @return 1 if stock was removed; 0 if the product is missing, inactive or has too little stock
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Product p
            SET p.stockQuantity = p.stockQuantity - :quantity, p.updatedAt = LOCAL DATETIME
            WHERE p.id = :id AND p.active = true AND p.stockQuantity >= :quantity
            """)
    int decreaseStock(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * Atomically adds stock back to a product, e.g. when an order is cancelled.
     *
     * @param id       the product id
     * @param quantity the quantity to add, greater than zero
     * @return 1 if stock was added; 0 if the product does not exist
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Product p
            SET p.stockQuantity = p.stockQuantity + :quantity, p.updatedAt = LOCAL DATETIME
            WHERE p.id = :id
            """)
    int increaseStock(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * Finds a product by its SKU, with its category.
     *
     * @param sku the unique stock-keeping unit
     * @return the product, or empty if none has this SKU
     */
    @EntityGraph(attributePaths = "category")
    Optional<Product> findBySku(String sku);

    /**
     * Checks whether a SKU is already taken.
     *
     * @param sku the SKU to check
     * @return {@code true} if a product with this SKU exists
     */
    boolean existsBySku(String sku);

    /**
     * Checks whether another product already uses this SKU.
     *
     * @param sku the SKU to check
     * @param id  the id of the product being updated, excluded from the check
     * @return {@code true} if a different product has this SKU
     */
    boolean existsBySkuAndIdNot(String sku, Long id);

    /**
     * Checks whether a category still has products.
     *
     * @param categoryId the category id
     * @return {@code true} if at least one product belongs to the category
     */
    boolean existsByCategoryId(Long categoryId);

    /**
     * Lists active products, with their category.
     *
     * @param pageable page number, size and sort
     * @return one page of active products
     */
    @EntityGraph(attributePaths = "category")
    Page<Product> findByActiveTrue(Pageable pageable);

    /**
     * Lists the products of one category, with that category.
     *
     * @param categoryId the category id
     * @param pageable   page number, size and sort
     * @return one page of products in the category
     */
    @EntityGraph(attributePaths = "category")
    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    /**
     * Lists the active products of one category, with that category.
     *
     * @param categoryId the category id
     * @param pageable   page number, size and sort
     * @return one page of active products in the category
     */
    @EntityGraph(attributePaths = "category")
    Page<Product> findByCategoryIdAndActiveTrue(Long categoryId, Pageable pageable);
}
