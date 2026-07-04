package com.smartclaim.claim.dto;

import java.util.List;

public record ClaimDetailResponse(
        ClaimResponse claim,
        List<ClaimStatusHistoryResponse> statusHistory
) {
}
