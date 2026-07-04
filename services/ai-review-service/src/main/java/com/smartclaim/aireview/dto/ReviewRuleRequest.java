package com.smartclaim.aireview.dto;

import jakarta.validation.constraints.NotBlank;

public record ReviewRuleRequest(
        @NotBlank String ruleName,
        @NotBlank String conditionExpr,
        @NotBlank String fallbackAction,
        boolean active
) {
}
