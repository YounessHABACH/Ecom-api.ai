package com.ynshb.ecom.mapper;

import com.ynshb.ecom.dto.ProductRequest;
import com.ynshb.ecom.dto.ProductResponse;
import com.ynshb.ecom.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

/**
 * Maps {@link Product} to and from its DTOs. The category relation is resolved by the service.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {

    /**
     * Creates a new, unsaved product from a request. {@code active} defaults to true.
     *
     * @param request the validated request
     * @return the product without id, category or timestamps
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "active", defaultValue = "true")
    Product toEntity(ProductRequest request);

    /**
     * Converts a product to its API representation. The category must be loaded.
     *
     * @param product the product
     * @return the response body
     */
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    ProductResponse toResponse(Product product);

    /**
     * Copies the request fields onto an existing product. A missing {@code active} keeps the current value.
     *
     * @param request the validated request
     * @param product the managed product to update
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "active", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(ProductRequest request, @MappingTarget Product product);
}
