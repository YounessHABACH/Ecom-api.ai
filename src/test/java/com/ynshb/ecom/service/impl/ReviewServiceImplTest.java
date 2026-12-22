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
import com.ynshb.ecom.mapper.ReviewMapperImpl;
import com.ynshb.ecom.repository.CustomerRepository;
import com.ynshb.ecom.repository.OrderRepository;
import com.ynshb.ecom.repository.ProductRepository;
import com.ynshb.ecom.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    private static final long PRODUCT_ID = 11L;
    private static final long CUSTOMER_ID = 1L;

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private OrderRepository orderRepository;
    @Spy
    private ReviewMapper reviewMapper = new ReviewMapperImpl();
    @InjectMocks
    private ReviewServiceImpl reviewService;

    private final Product product = Product.builder().id(PRODUCT_ID).build();
    private final Customer customer = Customer.builder().id(CUSTOMER_ID).firstName("Jane").lastName("Doe").build();
    private final ReviewRequest request = ReviewRequest.builder()
            .customerId(CUSTOMER_ID).rating(5).comment("Great").build();

    @Test
    void should_saveReview_when_productWasDeliveredToCustomer() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        when(orderRepository.existsByCustomerIdAndStatusAndItemsProductId(CUSTOMER_ID, OrderStatus.DELIVERED, PRODUCT_ID))
                .thenReturn(true);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        ReviewResponse response = reviewService.create(PRODUCT_ID, request);

        // Assert
        assertThat(response).isEqualTo(ReviewResponse.builder()
                .productId(PRODUCT_ID).customerId(CUSTOMER_ID).customerFirstName("Jane").rating(5).comment("Great").build());
    }

    @Test
    void should_throwBusinessRule_when_customerHasNoDeliveredOrderWithProduct() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        when(orderRepository.existsByCustomerIdAndStatusAndItemsProductId(CUSTOMER_ID, OrderStatus.DELIVERED, PRODUCT_ID))
                .thenReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> reviewService.create(PRODUCT_ID, request))
                .isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void should_throwResourceNotFound_when_productDoesNotExist() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> reviewService.create(PRODUCT_ID, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product with id 11 was not found");
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void should_throwResourceNotFound_when_customerDoesNotExist() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> reviewService.create(PRODUCT_ID, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Customer with id 1 was not found");
        verifyNoInteractions(reviewRepository);
    }

    @Test
    void should_throwResourceNotFound_when_listingReviewsOfUnknownProduct() {
        // Arrange
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> reviewService.listByProduct(PRODUCT_ID, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(reviewRepository);
    }
}
