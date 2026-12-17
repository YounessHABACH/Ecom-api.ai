package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.CategoryRequest;
import com.ynshb.ecom.dto.CategoryResponse;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.DuplicateResourceException;
import com.ynshb.ecom.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@RequiredArgsConstructor
class CategoryControllerTest {

    private static final String VALID_CATEGORY = """
            { "name": "Toys", "slug": "toys" }
            """;

    private final MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void should_return201WithLocation_when_categoryIsCreated() throws Exception {
        // Arrange
        when(categoryService.create(any(CategoryRequest.class)))
                .thenReturn(CategoryResponse.builder().id(5L).name("Toys").slug("toys").build());

        // Act & Assert
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(VALID_CATEGORY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/categories/5")))
                .andExpect(jsonPath("$.slug").value("toys"));
    }

    @Test
    void should_return400_when_slugIsNotLowercaseWithHyphens() throws Exception {
        // Arrange
        String body = """
                { "name": "Toys", "slug": "Toys And Games" }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("slug"));
    }

    @Test
    void should_return409_when_nameIsTaken() throws Exception {
        // Arrange
        when(categoryService.create(any(CategoryRequest.class)))
                .thenThrow(new DuplicateResourceException("Category", "name", "Toys"));

        // Act & Assert
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(VALID_CATEGORY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Category with name 'Toys' already exists"));
    }

    @Test
    void should_return204_when_categoryIsDeleted() throws Exception {
        // Arrange
        Long categoryId = 5L;

        // Act & Assert
        mockMvc.perform(delete("/api/v1/categories/{id}", categoryId))
                .andExpect(status().isNoContent());
        verify(categoryService).delete(categoryId);
    }

    @Test
    void should_return422_when_categoryStillHasProducts() throws Exception {
        // Arrange
        doThrow(new BusinessRuleException("Category 5 still has products; move or delete them first"))
                .when(categoryService).delete(5L);

        // Act & Assert
        mockMvc.perform(delete("/api/v1/categories/5"))
                .andExpect(status().isUnprocessableContent());
    }
}
