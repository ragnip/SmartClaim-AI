package com.smartclaim.aireview.ai;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MockAiClientTest {

    private final MockAiClient client = new MockAiClient();

    @Test
    void analyze_recommendsApprove_forLowClaimAmount() {
        AiAnalysisResult result = client.analyze(new AiAnalysisRequest("Minor scratch", "Auto", new BigDecimal("10000")));

        assertThat(result.fraudRiskScore()).isEqualByComparingTo("0.01");
        assertThat(result.recommendedAction()).isEqualTo("APPROVE_RECOMMENDED");
        assertThat(result.claimCategory()).isEqualTo("Auto");
    }

    @Test
    void analyze_recommendsManualReview_forModerateClaimAmount() {
        AiAnalysisResult result = client.analyze(new AiAnalysisRequest("Water damage", "Home", new BigDecimal("500000")));

        assertThat(result.fraudRiskScore()).isEqualByComparingTo("0.5");
        assertThat(result.recommendedAction()).isEqualTo("MANUAL_REVIEW");
    }

    @Test
    void analyze_recommendsEscalation_forHighClaimAmount() {
        AiAnalysisResult result = client.analyze(new AiAnalysisRequest("Total loss", "Auto", new BigDecimal("900000")));

        assertThat(result.fraudRiskScore()).isEqualByComparingTo("0.9");
        assertThat(result.recommendedAction()).isEqualTo("ESCALATE_TO_SIU");
    }

    @Test
    void analyze_capsFraudRiskScoreAt095_forVeryLargeClaimAmount() {
        AiAnalysisResult result = client.analyze(new AiAnalysisRequest("Catastrophic loss", "Home", new BigDecimal("5000000")));

        assertThat(result.fraudRiskScore()).isEqualByComparingTo("0.95");
    }

    @Test
    void analyze_truncatesLongDescriptionsInSummary() {
        String longDescription = "x".repeat(300);
        AiAnalysisResult result = client.analyze(new AiAnalysisRequest(longDescription, "Auto", new BigDecimal("1000")));

        assertThat(result.claimSummary()).hasSizeLessThan(longDescription.length());
        assertThat(result.claimSummary()).endsWith("...");
    }

    @Test
    void analyze_alwaysReturnsHighConfidence() {
        AiAnalysisResult result = client.analyze(new AiAnalysisRequest("desc", "Auto", new BigDecimal("1000")));
        assertThat(result.confidenceScore()).isEqualByComparingTo("0.90");
    }
}
