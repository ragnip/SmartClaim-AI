package com.smartclaim.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record DecisionRequest(
        @NotBlank @Pattern(regexp = "APPROVED|REJECTED|INFO_REQUESTED") String decision,
        String reason
) {
}
