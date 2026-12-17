package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.CustomerRequest;
import com.ynshb.ecom.dto.CustomerResponse;
import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.DuplicateResourceException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.CustomerMapper;
import com.ynshb.ecom.mapper.CustomerMapperImpl;
import com.ynshb.ecom.repository.CustomerRepository;
import com.ynshb.ecom.repository.OrderRepository;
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
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private OrderRepository orderRepository;
    @Spy
    private CustomerMapper customerMapper = new CustomerMapperImpl();
    @InjectMocks
    private CustomerServiceImpl customerService;

    private final CustomerRequest request = CustomerRequest.builder()
            .firstName("Jane").lastName("Doe").email("jane@example.com").build();

    @Test
    void should_saveCustomer_when_emailIsFree() {
        // Arrange
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CustomerResponse response = customerService.create(request);

        // Assert
        assertThat(response.getEmail()).isEqualTo("jane@example.com");
    }

    @Test
    void should_throwDuplicateResource_when_emailIsTaken() {
        // Arrange
        when(customerRepository.existsByEmail("jane@example.com")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> customerService.create(request))
                .isInstanceOf(DuplicateResourceException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void should_updateCustomer_when_emailIsUnchanged() {
        // Arrange
        Customer customer = Customer.builder().id(4L).firstName("Old").lastName("Name").email("jane@example.com").build();
        when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));
        when(customerRepository.existsByEmailAndIdNot("jane@example.com", 4L)).thenReturn(false);

        // Act
        CustomerResponse response = customerService.update(4L, request);

        // Assert
        assertThat(response).extracting(CustomerResponse::getFirstName, CustomerResponse::getLastName)
                .containsExactly("Jane", "Doe");
    }

    @Test
    void should_throwResourceNotFound_when_customerDoesNotExist() {
        // Arrange
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> customerService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void should_throwBusinessRule_when_deletingCustomerWithOrders() {
        // Arrange
        when(customerRepository.findById(4L)).thenReturn(Optional.of(Customer.builder().id(4L).build()));
        when(orderRepository.existsByCustomerId(4L)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> customerService.delete(4L))
                .isInstanceOf(BusinessRuleException.class);
        verify(customerRepository, never()).delete(any());
    }
}
