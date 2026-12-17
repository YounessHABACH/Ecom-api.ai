package com.ynshb.ecom.exception;

/**
 * Thrown when creating or updating a resource would duplicate a unique value. Translated to HTTP 409.
 */
public class DuplicateResourceException extends RuntimeException {

    /**
     * Creates the exception for a duplicated field value.
     *
     * @param resource the resource name, e.g. {@code "Customer"}
     * @param field    the unique field, e.g. {@code "email"}
     * @param value    the value that is already taken
     */
    public DuplicateResourceException(String resource, String field, Object value) {
        super("%s with %s '%s' already exists".formatted(resource, field, value));
    }
}
