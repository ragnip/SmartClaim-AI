package com.smartclaim.aireview.ai;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Structured JSON schema validation - rejects malformed AI responses before they can be persisted or acted on. */
@Component
public class AiResponseValidator {

    public void validate(AiAnalysisResult result) {
        List<String> problems = new ArrayList<>();

        if (isBlank(result.claimSummary())) {
            problems.add("claimSummary is blank");
        }
        if (isBlank(result.claimCategory())) {
            problems.add("claimCategory is blank");
        }
        if (isBlank(result.recommendedAction())) {
            problems.add("recommendedAction is blank");
        }
        if (isBlank(result.fraudRiskReason())) {
            problems.add("fraudRiskReason is blank");
        }
        if (!isValidScore(result.fraudRiskScore())) {
            problems.add("fraudRiskScore must be a number between 0 and 1");
        }
        if (!isValidScore(result.confidenceScore())) {
            problems.add("confidenceScore must be a number between 0 and 1");
        }

        if (!problems.isEmpty()) {
            throw new InvalidAiResponseException("AI response failed schema validation: " + String.join("; ", problems));
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isValidScore(BigDecimal score) {
        return score != null && score.compareTo(BigDecimal.ZERO) >= 0 && score.compareTo(BigDecimal.ONE) <= 0;
    }
}
