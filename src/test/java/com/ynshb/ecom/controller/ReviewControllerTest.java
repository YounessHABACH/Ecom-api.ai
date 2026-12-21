package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.ReviewRequest;
import com.ynshb.ecom.dto.ReviewResponse;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewController.class)
@RequiredArgsConstructor
class ReviewControllerTest {

    private static final String REVIEWS_URL = "/api/v1/products/11/reviews";
    private static final String VALID_REVIEW = """
            { "customerId": 1, "rating": 5, "comment": "Great" }
            """;

    private final MockMvc mockMvc;

    @MockitoBean
    private ReviewService reviewService;

    @Test
    void should_return201_when_reviewIsPosted() throws Exception {
        // Arrange
        ReviewRequest request = ReviewRequest.builder().customerId(1L).rating(5).comment("Great").build();
        when(reviewService.create(11L, request)).thenReturn(ReviewResponse.builder()
                .id(7L).productId(11L).customerId(1L).customerFirstName("Jane").rating(5).comment("Great").build());

        // Act & Assert
        mockMvc.perform(post(REVIEWS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_REVIEW))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.customerFirstName").value("Jane"));
    }

    @ParameterizedTest(name = "{1} invalid: {0}")
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            { "customerId": 1, "rating": 0, "comment": "x" } | rating
            { "customerId": 1, "rating": 6, "comment": "x" } | rating
            { "customerId": 1, "comment": "x" }              | rating
            { "customerId": 1, "rating": 5, "comment": " " } | comment
            { "rating": 5, "comment": "x" }                  | customerId
            """)
    void should_return400WithFieldError_when_fieldIsInvalid(String body, String field) throws Exception {
        // Arrange
        String invalidBody = body;

        // Act & Assert
        mockMvc.perform(post(REVIEWS_URL).contentType(MediaType.APPLICATION_JSON).content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
        verifyNoInteractions(reviewService);
    }

    @Test
    void should_return400_when_commentIsTooLong() throws Exception {
        // Arrange
        String body = VALID_REVIEW.replace("Great", "x".repeat(1001));

        // Act & Assert
        mockMvc.perform(post(REVIEWS_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("comment"));
    }

    @Test
    void should_return400_when_ratingIsNotAWholeNumber() throws Exception {
        // Arrange
        String body = VALID_REVIEW.replace("5", "4.5");

        // Act & Assert
        mockMvc.perform(post(REVIEWS_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(reviewService);
    }

    @Test
    void should_return404_when_productDoesNotExist() throws Exception {
        // Arrange
        when(reviewService.create(eq(11L), any(ReviewRequest.class)))
                .thenThrow(new ResourceNotFoundException("Product", 11L));

        // Act & Assert
        mockMvc.perform(post(REVIEWS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_REVIEW))
                .andExpect(status().isNotFound());
    }

    @Test
    void should_return422_when_productWasNotDeliveredToCustomer() throws Exception {
        // Arrange
        when(reviewService.create(eq(11L), any(ReviewRequest.class)))
                .thenThrow(new BusinessRuleException("Not delivered"));

        // Act & Assert
        mockMvc.perform(post(REVIEWS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_REVIEW))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Not delivered"));
    }

    @Test
    void should_returnNewestFirstPage_when_listingWithoutParameters() throws Exception {
        // Arrange
        PageRequest defaultPage = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        when(reviewService.listByProduct(11L, defaultPage))
                .thenReturn(new PageImpl<>(List.of(ReviewResponse.builder().id(7L).build()), defaultPage, 1));

        // Act & Assert
        mockMvc.perform(get(REVIEWS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }
}
