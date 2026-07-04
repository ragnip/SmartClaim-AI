package com.smartclaim.claim.dto;

import java.util.Map;

public record ManagerDashboardSummaryResponse(
        long totalClaims,
        Map<String, Long> claimsByStatus,
        Double avgProcessingTimeHours,
        Map<String, Long> analystWorkload
) {
}
