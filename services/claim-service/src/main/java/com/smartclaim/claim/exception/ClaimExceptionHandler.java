package com.smartclaim.claim.exception;

import com.smartclaim.common.web.ApiError;
import com.smartclaim.common.web.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ClaimExceptionHandler {

    @ExceptionHandler(InvalidClaimStatusTransitionException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidTransition(InvalidClaimStatusTransitionException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ApiError.of("INVALID_STATUS_TRANSITION", ex.getMessage())));
    }
}
