package com.smartclaim.claim.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignClaimRequest(
        @NotNull UUID analystId
) {
}
