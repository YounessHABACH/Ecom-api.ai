package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.ProductRequest;
import com.ynshb.ecom.dto.ProductResponse;
import com.ynshb.ecom.entity.Category;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.exception.DuplicateResourceException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.ProductMapper;
import com.ynshb.ecom.repository.CategoryRepository;
import com.ynshb.ecom.repository.ProductRepository;
import com.ynshb.ecom.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the product catalogue.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private static final String RESOURCE = "Product";

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateResourceException(RESOURCE, "sku", request.getSku());
        }
        Product product = productMapper.toEntity(request);
        product.setCategory(findCategory(request.getCategoryId()));
        return productMapper.toResponse(productRepository.save(product));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ProductResponse getById(Long id) {
        return productMapper.toResponse(findProduct(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<ProductResponse> list(Long categoryId, boolean activeOnly, Pageable pageable) {
        Page<Product> products;
        if (categoryId != null && activeOnly) {
            products = productRepository.findByCategoryIdAndActiveTrue(categoryId, pageable);
        } else if (categoryId != null) {
            products = productRepository.findByCategoryId(categoryId, pageable);
        } else if (activeOnly) {
            products = productRepository.findByActiveTrue(pageable);
        } else {
            products = productRepository.findAll(pageable);
        }
        return products.map(productMapper::toResponse);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findProduct(id);
        if (productRepository.existsBySkuAndIdNot(request.getSku(), id)) {
            throw new DuplicateResourceException(RESOURCE, "sku", request.getSku());
        }
        productMapper.update(request, product);
        if (!product.getCategory().getId().equals(request.getCategoryId())) {
            product.setCategory(findCategory(request.getCategoryId()));
        }
        // Flush now so the response carries the new updatedAt.
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void delete(Long id) {
        findProduct(id).setActive(false);
    }

    /**
     * Loads a product with its category.
     *
     * @param id the product id
     * @return the product
     * @throws ResourceNotFoundException if it does not exist
     */
    private Product findProduct(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    /**
     * Loads a category.
     *
     * @param id the category id
     * @return the category
     * @throws ResourceNotFoundException if it does not exist
     */
    private Category findCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }
}
