package com.ynshb.ecom.exception;

/**
 * Thrown when a requested resource does not exist. Translated to HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Creates the exception for a resource looked up by id.
     *
     * @param resource the resource name, e.g. {@code "Product"}
     * @param id       the id that was not found
     */
    public ResourceNotFoundException(String resource, Object id) {
        super("%s with id %s was not found".formatted(resource, id));
    }

    /**
     * Creates the exception with a custom message.
     *
     * @param message the client-safe message
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
