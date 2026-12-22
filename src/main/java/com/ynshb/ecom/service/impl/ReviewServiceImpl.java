package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.ReviewRequest;
import com.ynshb.ecom.dto.ReviewResponse;
import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.entity.Review;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.ReviewMapper;
import com.ynshb.ecom.repository.CustomerRepository;
import com.ynshb.ecom.repository.OrderRepository;
import com.ynshb.ecom.repository.ProductRepository;
import com.ynshb.ecom.repository.ReviewRepository;
import com.ynshb.ecom.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages product reviews.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final ReviewMapper reviewMapper;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ReviewResponse create(Long productId, ReviewRequest request) {
        Long customerId = request.getCustomerId();
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
        if (!orderRepository.existsByCustomerIdAndStatusAndItemsProductId(customerId, OrderStatus.DELIVERED, productId)) {
            throw new BusinessRuleException("Customer %d can only review product %d after an order containing it is delivered"
                    .formatted(customerId, productId));
        }
        Review review = reviewMapper.toEntity(request);
        review.setProduct(product);
        review.setCustomer(customer);
        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<ReviewResponse> listByProduct(Long productId, Pageable pageable) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", productId);
        }
        return reviewRepository.findByProductId(productId, pageable).map(reviewMapper::toResponse);
    }
}
