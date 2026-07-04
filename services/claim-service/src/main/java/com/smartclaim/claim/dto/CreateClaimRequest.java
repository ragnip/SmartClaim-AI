package com.smartclaim.claim.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateClaimRequest(
        @NotBlank String policyNumber,
        @NotNull UUID categoryId,
        @NotBlank String description,
        @NotNull @DecimalMin(value = "0.01") BigDecimal claimAmount
) {
}
