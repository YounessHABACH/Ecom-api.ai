package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.ReviewRequest;
import com.ynshb.ecom.dto.ReviewResponse;
import com.ynshb.ecom.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the reviews of a product.
 */
@RestController
@RequestMapping("/api/v1/products/{productId}/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /**
     * Posts a review on a product.
     *
     * @param productId the product id
     * @param request   the customer, rating and comment
     * @return 201 with the created review
     */
    @PostMapping
    public ResponseEntity<ReviewResponse> create(@PathVariable Long productId, @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(productId, request));
    }

    /**
     * Lists the reviews of a product, newest first by default.
     *
     * @param productId the product id
     * @param pageable  page, size and sort; the id breaks ties between reviews posted in the same second
     * @return 200 with one page of reviews
     */
    @GetMapping
    public ResponseEntity<PagedModel<ReviewResponse>> list(
            @PathVariable Long productId,
            @PageableDefault(size = 20, sort = {"createdAt", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(reviewService.listByProduct(productId, pageable)));
    }
}
