package com.smartclaim.claim.dto;

import com.smartclaim.claim.entity.ClaimCategory;

import java.util.List;

public record ClaimCategoryResponse(
        String id,
        String name,
        List<String> requiredDocuments
) {

    public static ClaimCategoryResponse from(ClaimCategory category) {
        return new ClaimCategoryResponse(category.getId().toString(), category.getName(), category.getRequiredDocuments());
    }
}
