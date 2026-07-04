package com.smartclaim.claim.dto;

import com.smartclaim.claim.entity.Claim;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ClaimResponse(
        String id,
        String claimNumber,
        String policyNumber,
        String customerId,
        String categoryId,
        String categoryName,
        List<String> requiredDocuments,
        String description,
        BigDecimal claimAmount,
        String status,
        String assignedAnalystId,
        Instant createdAt,
        Instant updatedAt
) {

    public static ClaimResponse from(Claim claim) {
        return new ClaimResponse(
                claim.getId().toString(),
                claim.getClaimNumber(),
                claim.getPolicyNumber(),
                claim.getCustomerId().toString(),
                claim.getCategory().getId().toString(),
                claim.getCategory().getName(),
                claim.getCategory().getRequiredDocuments(),
                claim.getDescription(),
                claim.getClaimAmount(),
                claim.getStatus().name(),
                claim.getAssignedAnalystId() == null ? null : claim.getAssignedAnalystId().toString(),
                claim.getCreatedAt(),
                claim.getUpdatedAt()
        );
    }
}
