package com.smartclaim.aireview.ai;

import java.math.BigDecimal;

/** What every AiClient implementation needs. Missing-document detection is NOT part of this
 * contract - claim-service already knows deterministically which required document types are
 * missing (it's a simple set difference), so AiReviewOrchestrator computes that itself rather
 * than trusting an LLM to get a purely mechanical comparison right. */
public record AiAnalysisRequest(
        String description,
        String categoryName,
        BigDecimal claimAmount
) {
}
