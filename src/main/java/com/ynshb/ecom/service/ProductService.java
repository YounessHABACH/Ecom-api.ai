package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.ProductRequest;
import com.ynshb.ecom.dto.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Use cases for the product catalogue.
 */
public interface ProductService {

    /**
     * Creates a product in an existing category.
     *
     * @param request the product data
     * @return the created product
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException  if the category does not exist
     * @throws com.ynshb.ecom.exception.DuplicateResourceException if the SKU is taken
     */
    ProductResponse create(ProductRequest request);

    /**
     * Gets one product.
     *
     * @param id the product id
     * @return the product
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if it does not exist
     */
    ProductResponse getById(Long id);

    /**
     * Lists products, optionally only one category and/or only active ones.
     *
     * @param categoryId the category to filter on, or {@code null} for all categories
     * @param activeOnly {@code true} to leave out deactivated products
     * @param pageable   page number, size and sort
     * @return one page of products
     */
    Page<ProductResponse> list(Long categoryId, boolean activeOnly, Pageable pageable);

    /**
     * Replaces a product's data.
     *
     * @param id      the product id
     * @param request the new data
     * @return the updated product
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException  if the product or category does not exist
     * @throws com.ynshb.ecom.exception.DuplicateResourceException if the SKU belongs to another product
     */
    ProductResponse update(Long id, ProductRequest request);

    /**
     * Deactivates a product. Products are never removed because past orders reference them.
     *
     * @param id the product id
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if it does not exist
     */
    void delete(Long id);
}
