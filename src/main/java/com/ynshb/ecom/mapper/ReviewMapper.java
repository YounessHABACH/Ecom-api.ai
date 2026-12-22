package com.ynshb.ecom.mapper;

import com.ynshb.ecom.dto.ReviewRequest;
import com.ynshb.ecom.dto.ReviewResponse;
import com.ynshb.ecom.entity.Review;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * Maps {@link Review} to and from its DTOs. Product and customer are resolved by the service.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReviewMapper {

    /**
     * Creates a new, unsaved review from a request.
     *
     * @param request the validated request
     * @return the review without id, product, customer or creation time
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "customer", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Review toEntity(ReviewRequest request);

    /**
     * Converts a review to its API representation. The customer must be loaded.
     *
     * @param review the review
     * @return the response body
     */
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "customerFirstName", source = "customer.firstName")
    ReviewResponse toResponse(Review review);
}
