package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.ProductRequest;
import com.ynshb.ecom.dto.ProductResponse;
import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.exception.DuplicateResourceException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.ProductMapper;
import com.ynshb.ecom.mapper.ProductMapperImpl;
import com.ynshb.ecom.repository.CategoryRepository;
import com.ynshb.ecom.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Spy
    private ProductMapper productMapper = new ProductMapperImpl();
    @InjectMocks
    private ProductServiceImpl productService;

    private final Category electronics = Category.builder().id(1L).name("Electronics").build();

    @Test
    void should_createActiveProduct_when_activeIsOmitted() {
        // Arrange
        ProductRequest request = request("SKU-1", null);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(electronics));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        ProductResponse response = productService.create(request);

        // Assert
        assertThat(response)
                .extracting(ProductResponse::getActive, ProductResponse::getCategoryId, ProductResponse::getCategoryName)
                .containsExactly(true, 1L, "Electronics");
    }

    @Test
    void should_throwDuplicateResource_when_skuIsTaken() {
        // Arrange
        when(productRepository.existsBySku("SKU-1")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> productService.create(request("SKU-1", true)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void should_throwResourceNotFound_when_categoryDoesNotExist() {
        // Arrange
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> productService.create(request("SKU-1", true)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    @Test
    void should_keepActiveFlag_when_updateOmitsIt() {
        // Arrange
        Product product = Product.builder().id(3L).sku("SKU-1").active(false).category(electronics).build();
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));
        when(productRepository.saveAndFlush(product)).thenReturn(product);

        // Act
        ProductResponse response = productService.update(3L, request("SKU-1", null));

        // Assert
        assertThat(response.getActive()).isFalse();
    }

    @Test
    void should_deactivateProduct_when_deleted() {
        // Arrange
        Product product = Product.builder().id(3L).active(true).category(electronics).build();
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));

        // Act
        productService.delete(3L);

        // Assert
        assertThat(product.getActive()).isFalse();
        verify(productRepository, never()).delete(any());
    }

    private static ProductRequest request(String sku, Boolean active) {
        return ProductRequest.builder()
                .name("Mouse")
                .price(new BigDecimal("24.99"))
                .sku(sku)
                .stockQuantity(10)
                .active(active)
                .categoryId(1L)
                .build();
    }
}
