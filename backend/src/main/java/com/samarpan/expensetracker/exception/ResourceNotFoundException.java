package com.samarpan.expensetracker.exception;

/** HTTP 404 - the thing does not exist (or belongs to another user). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
