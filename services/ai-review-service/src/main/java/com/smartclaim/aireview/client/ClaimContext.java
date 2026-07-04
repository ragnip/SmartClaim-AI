package com.smartclaim.aireview.client;

import java.math.BigDecimal;
import java.util.List;

public record ClaimContext(
        String description,
        String categoryName,
        BigDecimal claimAmount,
        List<String> requiredDocuments
) {
}
