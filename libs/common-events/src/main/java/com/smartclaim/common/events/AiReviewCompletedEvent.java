package com.smartclaim.common.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Published by ai-review-service after a validated, schema-checked AI recommendation is persisted. */
public record AiReviewCompletedEvent(
        String claimId,
        String claimSummary,
        String claimCategory,
        List<String> missingDocuments,
        BigDecimal fraudRiskScore,
        BigDecimal confidenceScore,
        String recommendedAction,
        Instant occurredAt
) {
}
