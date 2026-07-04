package com.smartclaim.claim.dto;

import com.smartclaim.claim.entity.ClaimStatusHistory;

import java.time.Instant;

public record ClaimStatusHistoryResponse(
        String previousStatus,
        String newStatus,
        String changedBy,
        String reason,
        Instant createdAt
) {

    public static ClaimStatusHistoryResponse from(ClaimStatusHistory history) {
        return new ClaimStatusHistoryResponse(
                history.getPreviousStatus() == null ? null : history.getPreviousStatus().name(),
                history.getNewStatus().name(),
                history.getChangedBy().toString(),
                history.getReason(),
                history.getCreatedAt()
        );
    }
}
