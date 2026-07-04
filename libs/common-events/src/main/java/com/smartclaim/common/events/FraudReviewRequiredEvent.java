package com.smartclaim.common.events;

import java.math.BigDecimal;
import java.time.Instant;

/** Published by ai-review-service when the fraud risk score exceeds the configured threshold. */
public record FraudReviewRequiredEvent(
        String claimId,
        BigDecimal fraudRiskScore,
        String fraudRiskReason,
        Instant occurredAt
) {
}
