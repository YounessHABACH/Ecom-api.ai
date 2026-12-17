package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.entity.Product;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the atomic stock queries against the MySQL container. Each test is rolled back.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@RequiredArgsConstructor
class ProductRepositoryTest {

    private final ProductRepository productRepository;
    private final TestEntityManager entityManager;

    private Product product;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Category category = entityManager.persist(Category.builder()
                .name("Stock test " + suffix).slug("stock-test-" + suffix).build());
        product = entityManager.persistAndFlush(Product.builder()
                .name("Stock test product").price(new BigDecimal("9.99")).sku("STOCK-" + suffix)
                .stockQuantity(5).category(category).build());
    }

    @Test
    void should_decreaseStock_when_enoughStockIsLeft() {
        // Arrange
        int quantity = 5;

        // Act
        int updated = productRepository.decreaseStock(product.getId(), quantity);

        // Assert
        assertThat(updated).isEqualTo(1);
        assertThat(reloadedStock()).isZero();
    }

    @Test
    void should_leaveStockUnchanged_when_stockIsInsufficient() {
        // Arrange
        int quantity = 6;

        // Act
        int updated = productRepository.decreaseStock(product.getId(), quantity);

        // Assert
        assertThat(updated).isZero();
        assertThat(reloadedStock()).isEqualTo(5);
    }

    @Test
    void should_leaveStockUnchanged_when_productIsInactive() {
        // Arrange
        product.setActive(false);
        entityManager.flush();

        // Act
        int updated = productRepository.decreaseStock(product.getId(), 1);

        // Assert
        assertThat(updated).isZero();
        assertThat(reloadedStock()).isEqualTo(5);
    }

    @Test
    void should_increaseStock_when_stockIsReleased() {
        // Arrange
        int quantity = 3;

        // Act
        int updated = productRepository.increaseStock(product.getId(), quantity);

        // Assert
        assertThat(updated).isEqualTo(1);
        assertThat(reloadedStock()).isEqualTo(8);
    }

    @Test
    void should_updateNothing_when_productDoesNotExist() {
        // Arrange
        long unknownId = -1L;

        // Act
        int updated = productRepository.decreaseStock(unknownId, 1);

        // Assert
        assertThat(updated).isZero();
    }

    private int reloadedStock() {
        entityManager.clear();
        return entityManager.find(Product.class, product.getId()).getStockQuantity();
    }
}
