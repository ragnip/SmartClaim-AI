package com.smartclaim.aireview.ai;

import java.math.BigDecimal;

/** The exact JSON schema every provider (mock, Anthropic, OpenAI) must return. */
public record AiAnalysisResult(
        String claimSummary,
        String claimCategory,
        BigDecimal fraudRiskScore,
        String fraudRiskReason,
        String recommendedAction,
        BigDecimal confidenceScore
) {
}
