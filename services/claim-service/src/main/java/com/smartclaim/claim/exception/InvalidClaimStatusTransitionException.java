package com.smartclaim.claim.exception;

public class InvalidClaimStatusTransitionException extends RuntimeException {

    public InvalidClaimStatusTransitionException(String message) {
        super(message);
    }
}
