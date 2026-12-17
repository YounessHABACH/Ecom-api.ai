package com.ynshb.ecom.service;

import com.ynshb.ecom.dto.CustomerRequest;
import com.ynshb.ecom.dto.CustomerResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Use cases for customers.
 */
public interface CustomerService {

    /**
     * Registers a customer.
     *
     * @param request the customer data
     * @return the created customer
     * @throws com.ynshb.ecom.exception.DuplicateResourceException if the email is taken
     */
    CustomerResponse create(CustomerRequest request);

    /**
     * Gets one customer.
     *
     * @param id the customer id
     * @return the customer
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if it does not exist
     */
    CustomerResponse getById(Long id);

    /**
     * Lists customers.
     *
     * @param pageable page number, size and sort
     * @return one page of customers
     */
    Page<CustomerResponse> list(Pageable pageable);

    /**
     * Replaces a customer's data.
     *
     * @param id      the customer id
     * @param request the new data
     * @return the updated customer
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException  if it does not exist
     * @throws com.ynshb.ecom.exception.DuplicateResourceException if the email belongs to another customer
     */
    CustomerResponse update(Long id, CustomerRequest request);

    /**
     * Deletes a customer who has never ordered.
     *
     * @param id the customer id
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if it does not exist
     * @throws com.ynshb.ecom.exception.BusinessRuleException     if the customer has orders
     */
    void delete(Long id);
}
