package com.smartclaim.aireview.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Fallback rule applied by the Phase 5 pipeline when the LLM's confidence score is below threshold. */
@Entity
@Table(name = "review_rules")
public class ReviewRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "rule_name", nullable = false, unique = true)
    private String ruleName;

    @Column(name = "condition_expr", columnDefinition = "text", nullable = false)
    private String conditionExpr;

    @Column(name = "fallback_action", nullable = false)
    private String fallbackAction;

    @Column(nullable = false)
    private boolean active = true;

    protected ReviewRule() {
    }

    public ReviewRule(String ruleName, String conditionExpr, String fallbackAction, boolean active) {
        this.ruleName = ruleName;
        this.conditionExpr = conditionExpr;
        this.fallbackAction = fallbackAction;
        this.active = active;
    }

    public UUID getId() {
        return id;
    }

    public String getRuleName() {
        return ruleName;
    }

    public String getConditionExpr() {
        return conditionExpr;
    }

    public String getFallbackAction() {
        return fallbackAction;
    }

    public boolean isActive() {
        return active;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public void setConditionExpr(String conditionExpr) {
        this.conditionExpr = conditionExpr;
    }

    public void setFallbackAction(String fallbackAction) {
        this.fallbackAction = fallbackAction;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
