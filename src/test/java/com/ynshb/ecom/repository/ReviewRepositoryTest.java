package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.Review;
import com.ynshb.ecom.testsupport.MySqlTestContainer;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs against the shared Testcontainers MySQL loaded with {@code db/test-data.sql}. Each test is rolled back.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportTestcontainers(MySqlTestContainer.class)
@RequiredArgsConstructor
class ReviewRepositoryTest {

    // Demo data ids, see src/test/resources/db/test-data.sql
    private static final long ALICE_ID = 100L;
    private static final long MOUSE_ID = 100L;      // 2 reviews
    private static final long KEYBOARD_ID = 101L;   // no review

    private final ReviewRepository reviewRepository;
    private final TestEntityManager entityManager;

    @Test
    void should_returnNewestFirst_when_sortedByCreationDate() {
        // Arrange
        PageRequest newestFirst = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        // Act
        Page<Review> reviews = reviewRepository.findByProductId(MOUSE_ID, newestFirst);

        // Assert
        assertThat(reviews.getContent()).extracting(Review::getId).containsExactly(101L, 100L);
    }

    @Test
    void should_loadCustomerWithReviews_when_listingReviews() {
        // Arrange
        PageRequest firstPage = PageRequest.of(0, 20);

        // Act
        Page<Review> reviews = reviewRepository.findByProductId(MOUSE_ID, firstPage);

        // Assert
        assertThat(reviews.getContent()).isNotEmpty()
                .allSatisfy(review -> assertThat(Hibernate.isInitialized(review.getCustomer())).isTrue());
    }

    @Test
    void should_returnEmptyPage_when_productHasNoReviews() {
        // Arrange
        PageRequest firstPage = PageRequest.of(0, 20);

        // Act
        Page<Review> reviews = reviewRepository.findByProductId(KEYBOARD_ID, firstPage);

        // Assert
        assertThat(reviews.getContent()).isEmpty();
    }

    @Test
    void should_beRejectedByDatabase_when_ratingIsOutOfRange() {
        // Arrange
        Review review = Review.builder()
                .product(entityManager.find(Product.class, MOUSE_ID))
                .customer(entityManager.find(Customer.class, ALICE_ID))
                .rating(6)
                .comment("Off the scale")
                .build();

        // Act & Assert
        assertThatThrownBy(() -> reviewRepository.saveAndFlush(review))
                .hasStackTraceContaining("chk_reviews_rating");
    }
}
