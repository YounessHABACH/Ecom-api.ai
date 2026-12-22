package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.ReviewRequest;
import com.ynshb.ecom.dto.ReviewResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Use cases for product reviews.
 */
public interface ReviewService {

    /**
     * Posts a review. A customer may review the same product several times.
     *
     * @param productId the reviewed product
     * @param request   the customer, rating and comment
     * @return the created review
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if the product or customer does not exist
     * @throws com.ynshb.ecom.exception.BusinessRuleException     if the customer has no delivered order with the product
     */
    ReviewResponse create(Long productId, ReviewRequest request);

    /**
     * Lists the reviews of a product, including a deactivated one.
     *
     * @param productId the product id
     * @param pageable  page number, size and sort
     * @return one page of reviews
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if the product does not exist
     */
    Page<ReviewResponse> listByProduct(Long productId, Pageable pageable);
}
