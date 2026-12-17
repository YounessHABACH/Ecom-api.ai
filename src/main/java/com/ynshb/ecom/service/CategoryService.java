package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.CategoryRequest;
import com.ynshb.ecom.dto.CategoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Use cases for product categories.
 */
public interface CategoryService {

    /**
     * Creates a category.
     *
     * @param request the category data
     * @return the created category
     * @throws com.ynshb.ecom.exception.DuplicateResourceException if the name or slug is taken
     */
    CategoryResponse create(CategoryRequest request);

    /**
     * Gets one category.
     *
     * @param id the category id
     * @return the category
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if it does not exist
     */
    CategoryResponse getById(Long id);

    /**
     * Lists categories.
     *
     * @param pageable page number, size and sort
     * @return one page of categories
     */
    Page<CategoryResponse> list(Pageable pageable);

    /**
     * Replaces a category's data.
     *
     * @param id      the category id
     * @param request the new data
     * @return the updated category
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException  if it does not exist
     * @throws com.ynshb.ecom.exception.DuplicateResourceException if the name or slug belongs to another category
     */
    CategoryResponse update(Long id, CategoryRequest request);

    /**
     * Deletes a category that has no products.
     *
     * @param id the category id
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if it does not exist
     * @throws com.ynshb.ecom.exception.BusinessRuleException     if products still belong to it
     */
    void delete(Long id);
}
