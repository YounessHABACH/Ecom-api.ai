package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.CategoryRequest;
import com.ynshb.ecom.dto.CategoryResponse;
import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.DuplicateResourceException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.CategoryMapper;
import com.ynshb.ecom.repository.CategoryRepository;
import com.ynshb.ecom.repository.ProductRepository;
import com.ynshb.ecom.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages product categories.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private static final String RESOURCE = "Category";

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMapper categoryMapper;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        if (categoryRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException(RESOURCE, "name", request.getName());
        }
        if (categoryRepository.existsBySlug(request.getSlug())) {
            throw new DuplicateResourceException(RESOURCE, "slug", request.getSlug());
        }
        Category saved = categoryRepository.save(categoryMapper.toEntity(request));
        return categoryMapper.toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CategoryResponse getById(Long id) {
        return categoryMapper.toResponse(findCategory(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<CategoryResponse> list(Pageable pageable) {
        return categoryRepository.findAll(pageable).map(categoryMapper::toResponse);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = findCategory(id);
        if (categoryRepository.existsByNameAndIdNot(request.getName(), id)) {
            throw new DuplicateResourceException(RESOURCE, "name", request.getName());
        }
        if (categoryRepository.existsBySlugAndIdNot(request.getSlug(), id)) {
            throw new DuplicateResourceException(RESOURCE, "slug", request.getSlug());
        }
        categoryMapper.update(request, category);
        // Flush now so the response carries the new updatedAt.
        return categoryMapper.toResponse(categoryRepository.saveAndFlush(category));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void delete(Long id) {
        Category category = findCategory(id);
        if (productRepository.existsByCategoryId(id)) {
            throw new BusinessRuleException("Category %d still has products; move or delete them first".formatted(id));
        }
        categoryRepository.delete(category);
    }

    /**
     * Loads a category.
     *
     * @param id the category id
     * @return the category
     * @throws ResourceNotFoundException if it does not exist
     */
    private Category findCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
