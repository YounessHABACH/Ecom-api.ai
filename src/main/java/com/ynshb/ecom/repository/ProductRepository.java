package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Data access for {@link Product}. Queries that return products also fetch their category to avoid N+1 selects.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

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
}
