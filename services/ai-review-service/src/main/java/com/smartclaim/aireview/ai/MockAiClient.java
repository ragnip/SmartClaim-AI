package com.smartclaim.aireview.ai;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Deterministic, schema-identical stand-in for a real LLM - needs no API key, so the whole
 * platform is demoable end to end without any credentials (smartclaim.ai.provider=mock, the default).
 */
@Component("mock")
public class MockAiClient implements AiClient {

    private static final BigDecimal RISK_SCALE = BigDecimal.valueOf(1_000_000);
    private static final BigDecimal MAX_SCORE = BigDecimal.valueOf(0.95);
    private static final BigDecimal HIGH_RISK_THRESHOLD = BigDecimal.valueOf(0.7);
    private static final BigDecimal MODERATE_RISK_THRESHOLD = BigDecimal.valueOf(0.4);
    private static final int SUMMARY_MAX_LENGTH = 160;

    @Override
    public AiAnalysisResult analyze(AiAnalysisRequest request) {
        BigDecimal fraudRiskScore = request.claimAmount()
                .divide(RISK_SCALE, 4, RoundingMode.HALF_UP)
                .min(MAX_SCORE);

        String riskTier;
        String recommendedAction;
        if (fraudRiskScore.compareTo(HIGH_RISK_THRESHOLD) >= 0) {
            riskTier = "high";
            recommendedAction = "ESCALATE_TO_SIU";
        } else if (fraudRiskScore.compareTo(MODERATE_RISK_THRESHOLD) >= 0) {
            riskTier = "moderate";
            recommendedAction = "MANUAL_REVIEW";
        } else {
            riskTier = "low";
            recommendedAction = "APPROVE_RECOMMENDED";
        }

        String description = request.description();
        String summary = description.length() > SUMMARY_MAX_LENGTH
                ? description.substring(0, SUMMARY_MAX_LENGTH) + "..."
                : description;

        return new AiAnalysisResult(
                "Mock summary: " + summary,
                request.categoryName(),
                fraudRiskScore,
                "Mock analysis: claim amount of " + request.claimAmount() + " indicates " + riskTier + " relative fraud risk",
                recommendedAction,
                BigDecimal.valueOf(0.90)
        );
    }
}
