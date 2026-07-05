package com.smartclaim.aireview.ai;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiResponseValidatorTest {

    private final AiResponseValidator validator = new AiResponseValidator();

    private AiAnalysisResult validResult() {
        return new AiAnalysisResult(
                "A rear-end collision with moderate bumper damage.",
                "Auto",
                new BigDecimal("0.25"),
                "Claim amount is typical for this category.",
                "APPROVE_RECOMMENDED",
                new BigDecimal("0.9")
        );
    }

    @Test
    void validate_doesNotThrow_forWellFormedResponse() {
        assertThatCode(() -> validator.validate(validResult())).doesNotThrowAnyException();
    }

    @Test
    void validate_throws_whenClaimSummaryIsBlank() {
        AiAnalysisResult result = new AiAnalysisResult("", "Auto", new BigDecimal("0.2"), "reason", "APPROVE_RECOMMENDED", new BigDecimal("0.9"));
        assertThatThrownBy(() -> validator.validate(result)).isInstanceOf(InvalidAiResponseException.class);
    }

    @Test
    void validate_throws_whenFraudRiskScoreOutOfRange() {
        AiAnalysisResult result = new AiAnalysisResult("summary", "Auto", new BigDecimal("1.5"), "reason", "APPROVE_RECOMMENDED", new BigDecimal("0.9"));
        assertThatThrownBy(() -> validator.validate(result)).isInstanceOf(InvalidAiResponseException.class);
    }

    @Test
    void validate_throws_whenConfidenceScoreIsNegative() {
        AiAnalysisResult result = new AiAnalysisResult("summary", "Auto", new BigDecimal("0.2"), "reason", "APPROVE_RECOMMENDED", new BigDecimal("-0.1"));
        assertThatThrownBy(() -> validator.validate(result)).isInstanceOf(InvalidAiResponseException.class);
    }

    @Test
    void validate_throws_whenRecommendedActionIsBlank() {
        AiAnalysisResult result = new AiAnalysisResult("summary", "Auto", new BigDecimal("0.2"), "reason", "  ", new BigDecimal("0.9"));
        assertThatThrownBy(() -> validator.validate(result)).isInstanceOf(InvalidAiResponseException.class);
    }
}
