package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.ReviewRequest;
import com.ynshb.ecom.dto.ReviewResponse;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.testsupport.MySqlTestContainer;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the review rules through the real service and SQL, on the shared Testcontainers MySQL
 * loaded with {@code db/test-data.sql}. Each test is rolled back.
 */
@SpringBootTest
@Transactional
@ImportTestcontainers(MySqlTestContainer.class)
@RequiredArgsConstructor
class ReviewIntegrationTest {

    // Demo data ids, see src/test/resources/db/test-data.sql
    private static final long ALICE_ID = 100L;
    private static final long MOUSE_ID = 100L;      // delivered to Alice, 2 reviews
    private static final long KEYBOARD_ID = 101L;   // ordered by Alice, never delivered

    private final ReviewService reviewService;

    @Test
    void should_saveEveryReview_when_customerReviewsSameProductTwice() {
        // Arrange
        ReviewRequest first = request(3, "Scroll wheel is loud");
        ReviewRequest second = request(4, "Got used to it");

        // Act
        ReviewResponse firstSaved = reviewService.create(MOUSE_ID, first);
        ReviewResponse secondSaved = reviewService.create(MOUSE_ID, second);

        // Assert
        assertThat(reviewService.listByProduct(MOUSE_ID, PageRequest.of(0, 20)).getContent())
                .hasSize(4)
                .contains(firstSaved, secondSaved);
    }

    @Test
    void should_rejectReview_when_productWasNeverDelivered() {
        // Arrange
        ReviewRequest request = request(5, "Can't wait to receive it");

        // Act & Assert
        assertThatThrownBy(() -> reviewService.create(KEYBOARD_ID, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Customer 100 can only review product 101 after an order containing it is delivered");
    }

    private static ReviewRequest request(int rating, String comment) {
        return ReviewRequest.builder().customerId(ALICE_ID).rating(rating).comment(comment).build();
    }
}
