package com.ynshb.ecom.mapper;

import com.ynshb.ecom.dto.CustomerRequest;
import com.ynshb.ecom.dto.CustomerResponse;
import com.ynshb.ecom.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * Maps {@link Customer} to and from its DTOs.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CustomerMapper {

    /**
     * Creates a new, unsaved customer from a request.
     *
     * @param request the validated request
     * @return the customer without id or creation time
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Customer toEntity(CustomerRequest request);

    /**
     * Converts a customer to its API representation.
     *
     * @param customer the customer
     * @return the response body
     */
    CustomerResponse toResponse(Customer customer);

    /**
     * Copies every request field onto an existing customer.
     *
     * @param request  the validated request
     * @param customer the managed customer to update
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    void update(CustomerRequest request, @MappingTarget Customer customer);
}
