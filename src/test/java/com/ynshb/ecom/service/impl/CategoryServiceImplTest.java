package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.CategoryRequest;
import com.ynshb.ecom.dto.CategoryResponse;
import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.DuplicateResourceException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.CategoryMapper;
import com.ynshb.ecom.mapper.CategoryMapperImpl;
import com.ynshb.ecom.repository.CategoryRepository;
import com.ynshb.ecom.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductRepository productRepository;
    @Spy
    private CategoryMapper categoryMapper = new CategoryMapperImpl();
    @InjectMocks
    private CategoryServiceImpl categoryService;

    private final CategoryRequest request = CategoryRequest.builder().name("Toys").slug("toys").build();

    @Test
    void should_saveCategory_when_nameAndSlugAreFree() {
        // Arrange
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category category = invocation.getArgument(0);
            category.setId(5L);
            return category;
        });

        // Act
        CategoryResponse response = categoryService.create(request);

        // Assert
        assertThat(response).extracting(CategoryResponse::getId, CategoryResponse::getSlug).containsExactly(5L, "toys");
    }

    @Test
    void should_throwDuplicateResource_when_nameIsTaken() {
        // Arrange
        when(categoryRepository.existsByName("Toys")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Category with name 'Toys' already exists");
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void should_throwDuplicateResource_when_slugBelongsToAnotherCategory() {
        // Arrange
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(Category.builder().id(5L).build()));
        when(categoryRepository.existsBySlugAndIdNot("toys", 5L)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> categoryService.update(5L, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("slug");
    }

    @Test
    void should_throwResourceNotFound_when_categoryDoesNotExist() {
        // Arrange
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> categoryService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void should_throwBusinessRule_when_deletingCategoryWithProducts() {
        // Arrange
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(Category.builder().id(5L).build()));
        when(productRepository.existsByCategoryId(5L)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> categoryService.delete(5L))
                .isInstanceOf(BusinessRuleException.class);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void should_deleteCategory_when_itHasNoProducts() {
        // Arrange
        Category category = Category.builder().id(5L).build();
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(productRepository.existsByCategoryId(5L)).thenReturn(false);

        // Act
        categoryService.delete(5L);

        // Assert
        verify(categoryRepository).delete(category);
    }
}
