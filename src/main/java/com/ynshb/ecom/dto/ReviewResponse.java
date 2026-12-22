package com.ynshb.ecom.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Review as returned by the API. Reviews are public, so only the customer's first name is exposed.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponse {

    private Long id;
    private Long productId;
    private Long customerId;
    private String customerFirstName;
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;
}
