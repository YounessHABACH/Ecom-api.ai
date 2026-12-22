package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Data access for {@link Review}.
 */
public interface ReviewRepository extends JpaRepository<Review, Long> {

    /**
     * Lists the reviews of one product, with their customer to avoid N+1 selects.
     *
     * @param productId the product id
     * @param pageable  page number, size and sort
     * @return one page of reviews
     */
    @EntityGraph(attributePaths = "customer")
    Page<Review> findByProductId(Long productId, Pageable pageable);
}
