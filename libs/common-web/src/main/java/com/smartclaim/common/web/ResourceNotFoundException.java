package com.smartclaim.common.web;

/** Thrown by any service when a requested entity does not exist; mapped to HTTP 404 by GlobalExceptionHandler. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
