package com.ynshb.ecom.repository;

import com.ynshb.ecom.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Data access for {@link Category}.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Finds a category by its URL slug.
     *
     * @param slug the unique slug
     * @return the category, or empty if none has this slug
     */
    Optional<Category> findBySlug(String slug);

    /**
     * Checks whether a category name is already taken.
     *
     * @param name the name to check
     * @return {@code true} if a category with this name exists
     */
    boolean existsByName(String name);

    /**
     * Checks whether a category slug is already taken.
     *
     * @param slug the slug to check
     * @return {@code true} if a category with this slug exists
     */
    boolean existsBySlug(String slug);

    /**
     * Checks whether another category already uses this name.
     *
     * @param name the name to check
     * @param id   the id of the category being updated, excluded from the check
     * @return {@code true} if a different category has this name
     */
    boolean existsByNameAndIdNot(String name, Long id);

    /**
     * Checks whether another category already uses this slug.
     *
     * @param slug the slug to check
     * @param id   the id of the category being updated, excluded from the check
     * @return {@code true} if a different category has this slug
     */
    boolean existsBySlugAndIdNot(String slug, Long id);
}
