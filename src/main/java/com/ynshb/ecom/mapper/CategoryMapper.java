package com.ynshb.ecom.mapper;

import com.ynshb.ecom.dto.CategoryRequest;
import com.ynshb.ecom.dto.CategoryResponse;
import com.ynshb.ecom.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * Maps {@link Category} to and from its DTOs.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CategoryMapper {

    /**
     * Creates a new, unsaved category from a request.
     *
     * @param request the validated request
     * @return the category without id or timestamps
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Category toEntity(CategoryRequest request);

    /**
     * Converts a category to its API representation.
     *
     * @param category the category
     * @return the response body
     */
    CategoryResponse toResponse(Category category);

    /**
     * Copies every request field onto an existing category.
     *
     * @param request  the validated request
     * @param category the managed category to update
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void update(CategoryRequest request, @MappingTarget Category category);
}
