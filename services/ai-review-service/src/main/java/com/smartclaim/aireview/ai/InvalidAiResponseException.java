package com.smartclaim.aireview.ai;

/** Covers both a malformed/schema-violating AI response and a provider call that failed outright - both need the same fallback handling. */
public class InvalidAiResponseException extends RuntimeException {

    public InvalidAiResponseException(String message) {
        super(message);
    }

    public InvalidAiResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
