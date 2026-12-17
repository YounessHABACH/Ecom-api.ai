package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.testsupport.MySqlTestContainer;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the product queries, including the atomic stock updates, against the shared Testcontainers MySQL
 * loaded with {@code db/test-data.sql}. Each test is rolled back.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportTestcontainers(MySqlTestContainer.class)
@RequiredArgsConstructor
class ProductRepositoryTest {

    // Demo data ids, see src/test/resources/db/test-data.sql
    private static final long MOUSE_ID = 100L;        // active, 10 in stock
    private static final long KEYBOARD_ID = 101L;     // active, 3 in stock
    private static final long WEBCAM_ID = 102L;       // inactive, 20 in stock
    private static final long GADGETS_CATEGORY_ID = 100L;
    private static final long EMPTY_CATEGORY_ID = 101L;

    private final ProductRepository productRepository;
    private final TestEntityManager entityManager;

    @Test
    void should_decreaseStock_when_enoughStockIsLeft() {
        // Arrange
        int lastThreeUnits = 3;

        // Act
        int updated = productRepository.decreaseStock(KEYBOARD_ID, lastThreeUnits);

        // Assert
        assertThat(updated).isEqualTo(1);
        assertThat(reloadedStock(KEYBOARD_ID)).isZero();
    }

    @Test
    void should_leaveStockUnchanged_when_stockIsInsufficient() {
        // Arrange
        int oneMoreThanAvailable = 4;

        // Act
        int updated = productRepository.decreaseStock(KEYBOARD_ID, oneMoreThanAvailable);

        // Assert
        assertThat(updated).isZero();
        assertThat(reloadedStock(KEYBOARD_ID)).isEqualTo(3);
    }

    @Test
    void should_leaveStockUnchanged_when_productIsInactive() {
        // Arrange
        int quantity = 1;

        // Act
        int updated = productRepository.decreaseStock(WEBCAM_ID, quantity);

        // Assert
        assertThat(updated).isZero();
        assertThat(reloadedStock(WEBCAM_ID)).isEqualTo(20);
    }

    @Test
    void should_increaseStock_when_stockIsReleased() {
        // Arrange
        int quantity = 5;

        // Act
        int updated = productRepository.increaseStock(MOUSE_ID, quantity);

        // Assert
        assertThat(updated).isEqualTo(1);
        assertThat(reloadedStock(MOUSE_ID)).isEqualTo(15);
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

    @Test
    void should_excludeInactiveProducts_when_listingActiveProductsOfCategory() {
        // Arrange
        PageRequest firstPage = PageRequest.of(0, 20);

        // Act
        List<Product> products = productRepository
                .findByCategoryIdAndActiveTrue(GADGETS_CATEGORY_ID, firstPage).getContent();

        // Assert
        assertThat(products).extracting(Product::getId).containsExactlyInAnyOrder(MOUSE_ID, KEYBOARD_ID);
    }

    @Test
    void should_loadCategory_when_findingProductById() {
        // Arrange
        long productId = MOUSE_ID;

        // Act
        Product product = productRepository.findById(productId).orElseThrow();

        // Assert
        assertThat(product.getCategory().getName()).isEqualTo("Test Gadgets");
    }

    @Test
    void should_detectSkuOfAnotherProduct_when_checkingDuplicates() {
        // Arrange
        String mouseSku = "TEST-MOU-100";

        // Act
        boolean takenBySameProduct = productRepository.existsBySkuAndIdNot(mouseSku, MOUSE_ID);
        boolean takenForOtherProduct = productRepository.existsBySkuAndIdNot(mouseSku, KEYBOARD_ID);

        // Assert
        assertThat(new boolean[]{takenBySameProduct, takenForOtherProduct}).containsExactly(false, true);
    }

    @Test
    void should_reportProducts_only_when_categoryHasProducts() {
        // Arrange
        long usedCategory = GADGETS_CATEGORY_ID;
        long emptyCategory = EMPTY_CATEGORY_ID;

        // Act
        boolean usedHasProducts = productRepository.existsByCategoryId(usedCategory);
        boolean emptyHasProducts = productRepository.existsByCategoryId(emptyCategory);

        // Assert
        assertThat(new boolean[]{usedHasProducts, emptyHasProducts}).containsExactly(true, false);
    }

    private int reloadedStock(long productId) {
        entityManager.clear();
        return entityManager.find(Product.class, productId).getStockQuantity();
    }
}
