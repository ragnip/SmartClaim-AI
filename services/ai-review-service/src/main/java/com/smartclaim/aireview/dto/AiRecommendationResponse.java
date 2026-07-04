package com.smartclaim.aireview.dto;

import com.smartclaim.aireview.entity.AiRecommendation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AiRecommendationResponse(
        String claimId,
        String claimSummary,
        String claimCategory,
        List<String> missingDocuments,
        BigDecimal fraudRiskScore,
        String fraudRiskReason,
        String recommendedAction,
        BigDecimal confidenceScore,
        String modelProvider,
        String modelName,
        Instant createdAt
) {

    public static AiRecommendationResponse from(AiRecommendation r) {
        return new AiRecommendationResponse(
                r.getClaimId().toString(), r.getClaimSummary(), r.getClaimCategory(), r.getMissingDocuments(),
                r.getFraudRiskScore(), r.getFraudRiskReason(), r.getRecommendedAction(), r.getConfidenceScore(),
                r.getModelProvider(), r.getModelName(), r.getCreatedAt()
        );
    }
}
