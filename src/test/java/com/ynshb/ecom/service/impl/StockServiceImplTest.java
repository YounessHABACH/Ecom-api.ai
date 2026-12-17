package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @InjectMocks
    private StockServiceImpl stockService;

    @Test
    void should_decreaseStockInIdOrderAndReturnProducts_when_allProductsHaveStock() {
        // Arrange
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        quantities.put(7L, 1);
        quantities.put(3L, 2);
        when(productRepository.decreaseStock(anyLong(), anyInt())).thenReturn(1);
        Product first = Product.builder().id(3L).build();
        Product second = Product.builder().id(7L).build();
        when(productRepository.findAllById(List.of(3L, 7L))).thenReturn(List.of(first, second));

        // Act
        Map<Long, Product> reserved = stockService.reserve(quantities);

        // Assert
        InOrder inOrder = inOrder(productRepository);
        inOrder.verify(productRepository).decreaseStock(3L, 2);
        inOrder.verify(productRepository).decreaseStock(7L, 1);
        assertThat(reserved).containsOnlyKeys(3L, 7L);
    }

    @Test
    void should_throwBusinessRuleWithAvailableStock_when_stockIsInsufficient() {
        // Arrange
        when(productRepository.decreaseStock(3L, 5)).thenReturn(0);
        when(productRepository.findById(3L)).thenReturn(Optional.of(
                Product.builder().id(3L).sku("ELEC-MOU-001").active(true).stockQuantity(2).build()));

        // Act & Assert
        assertThatThrownBy(() -> stockService.reserve(Map.of(3L, 5)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Insufficient stock for product ELEC-MOU-001: requested 5, available 2");
    }

    @Test
    void should_throwBusinessRule_when_productIsInactive() {
        // Arrange
        when(productRepository.decreaseStock(3L, 1)).thenReturn(0);
        when(productRepository.findById(3L)).thenReturn(Optional.of(
                Product.builder().id(3L).sku("ELEC-MOU-001").active(false).stockQuantity(50).build()));

        // Act & Assert
        assertThatThrownBy(() -> stockService.reserve(Map.of(3L, 1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Product ELEC-MOU-001 is not available");
    }

    @Test
    void should_throwResourceNotFound_when_productDoesNotExist() {
        // Arrange
        when(productRepository.decreaseStock(3L, 1)).thenReturn(0);
        when(productRepository.findById(3L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> stockService.reserve(Map.of(3L, 1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void should_stopAtFirstFailure_when_aProductCannotBeReserved() {
        // Arrange
        Map<Long, Integer> quantities = Map.of(1L, 1, 2L, 1);
        when(productRepository.decreaseStock(1L, 1)).thenReturn(0);
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> stockService.reserve(quantities))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(productRepository, never()).decreaseStock(eq(2L), anyInt());
    }

    @Test
    void should_increaseStock_when_stockIsReleased() {
        // Arrange
        when(productRepository.increaseStock(anyLong(), anyInt())).thenReturn(1);

        // Act
        stockService.release(Map.of(3L, 2, 7L, 1));

        // Assert
        verify(productRepository).increaseStock(3L, 2);
        verify(productRepository).increaseStock(7L, 1);
    }

    @Test
    void should_throwResourceNotFound_when_releasedProductNoLongerExists() {
        // Arrange
        when(productRepository.increaseStock(3L, 2)).thenReturn(0);

        // Act & Assert
        assertThatThrownBy(() -> stockService.release(Map.of(3L, 2)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
