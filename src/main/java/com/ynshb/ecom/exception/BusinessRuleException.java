package com.ynshb.ecom.exception;

/**
 * Thrown when a request is well-formed but breaks a business rule. Translated to HTTP 422.
 */
public class BusinessRuleException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message the client-safe explanation of the broken rule
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}
