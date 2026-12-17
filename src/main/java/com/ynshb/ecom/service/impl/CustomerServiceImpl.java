package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.CustomerRequest;
import com.ynshb.ecom.dto.CustomerResponse;
import com.ynshb.ecom.entity.Customer;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.DuplicateResourceException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.CustomerMapper;
import com.ynshb.ecom.repository.CustomerRepository;
import com.ynshb.ecom.repository.OrderRepository;
import com.ynshb.ecom.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages customers.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerServiceImpl implements CustomerService {

    private static final String RESOURCE = "Customer";

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final CustomerMapper customerMapper;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException(RESOURCE, "email", request.getEmail());
        }
        Customer saved = customerRepository.save(customerMapper.toEntity(request));
        return customerMapper.toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CustomerResponse getById(Long id) {
        return customerMapper.toResponse(findCustomer(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<CustomerResponse> list(Pageable pageable) {
        return customerRepository.findAll(pageable).map(customerMapper::toResponse);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = findCustomer(id);
        if (customerRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new DuplicateResourceException(RESOURCE, "email", request.getEmail());
        }
        customerMapper.update(request, customer);
        return customerMapper.toResponse(customer);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void delete(Long id) {
        Customer customer = findCustomer(id);
        if (orderRepository.existsByCustomerId(id)) {
            throw new BusinessRuleException("Customer %d has orders and cannot be deleted".formatted(id));
        }
        customerRepository.delete(customer);
    }

    /**
     * Loads a customer.
     *
     * @param id the customer id
     * @return the customer
     * @throws ResourceNotFoundException if it does not exist
     */
    private Customer findCustomer(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
