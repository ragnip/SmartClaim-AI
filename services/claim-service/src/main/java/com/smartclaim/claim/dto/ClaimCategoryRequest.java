package com.smartclaim.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ClaimCategoryRequest(
        @NotBlank String name,
        @NotEmpty List<String> requiredDocuments
) {
}
