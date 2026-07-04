package com.smartclaim.aireview.dto;

import com.smartclaim.aireview.entity.FraudScore;

import java.math.BigDecimal;
import java.time.Instant;

public record FraudScoreResponse(
        String claimId,
        BigDecimal score,
        String riskLevel,
        String reasoning,
        Instant createdAt
) {

    public static FraudScoreResponse from(FraudScore f) {
        return new FraudScoreResponse(f.getClaimId().toString(), f.getScore(), f.getRiskLevel(), f.getReasoning(), f.getCreatedAt());
    }
}
