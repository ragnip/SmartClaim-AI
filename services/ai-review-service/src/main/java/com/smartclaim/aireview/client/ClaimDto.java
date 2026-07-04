package com.smartclaim.aireview.client;

import java.math.BigDecimal;
import java.util.List;

/** Only the fields ai-review-service actually needs from claim-service's ClaimResponse. */
public record ClaimDto(
        String description,
        String categoryName,
        List<String> requiredDocuments,
        BigDecimal claimAmount
) {
}
