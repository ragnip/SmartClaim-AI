package com.smartclaim.claim.entity;

public enum ClaimStatus {
    SUBMITTED,
    DOCUMENTS_PENDING,
    VALIDATED,
    PENDING_AI_REVIEW,
    PENDING_ANALYST_REVIEW,
    APPROVED,
    REJECTED,
    INFO_REQUESTED;

    public boolean isTerminal() {
        return this == APPROVED || this == REJECTED;
    }
}
