package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.ProductRequest;
import com.ynshb.ecom.dto.ProductResponse;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@RequiredArgsConstructor
class ProductControllerTest {

    private final MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void should_return201_when_productIsCreated() throws Exception {
        // Arrange
        String body = """
                { "name": "Mouse", "price": 24.99, "sku": "ELEC-MOU-009", "stockQuantity": 10, "categoryId": 1 }
                """;
        when(productService.create(any(ProductRequest.class))).thenReturn(ProductResponse.builder()
                .id(11L).sku("ELEC-MOU-009").price(new BigDecimal("24.99")).active(true).build());

        // Act & Assert
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(24.99))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void should_return400_when_priceAndStockAreInvalid() throws Exception {
        // Arrange
        String body = """
                { "name": "Mouse", "price": 0, "sku": "ELEC-MOU-009", "stockQuantity": -1, "categoryId": 1 }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(containsInAnyOrder("price", "stockQuantity")));
    }

    @Test
    void should_return404_when_productDoesNotExist() throws Exception {
        // Arrange
        when(productService.getById(99L)).thenThrow(new ResourceNotFoundException("Product", 99L));

        // Act & Assert
        mockMvc.perform(get("/api/v1/products/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void should_passFilters_when_listingProducts() throws Exception {
        // Arrange
        when(productService.list(eq(1L), eq(true), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ProductResponse.builder().id(11L).build())));

        // Act & Assert
        mockMvc.perform(get("/api/v1/products").param("categoryId", "1").param("activeOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(11));
    }

    @Test
    void should_return204_when_productIsDeleted() throws Exception {
        // Arrange
        Long productId = 11L;

        // Act & Assert
        mockMvc.perform(delete("/api/v1/products/{id}", productId))
                .andExpect(status().isNoContent());
        verify(productService).delete(productId);
    }
}
