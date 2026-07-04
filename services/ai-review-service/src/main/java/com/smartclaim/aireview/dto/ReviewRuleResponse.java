package com.smartclaim.aireview.dto;

import com.smartclaim.aireview.entity.ReviewRule;

public record ReviewRuleResponse(
        String id,
        String ruleName,
        String conditionExpr,
        String fallbackAction,
        boolean active
) {

    public static ReviewRuleResponse from(ReviewRule rule) {
        return new ReviewRuleResponse(rule.getId().toString(), rule.getRuleName(), rule.getConditionExpr(),
                rule.getFallbackAction(), rule.isActive());
    }
}
