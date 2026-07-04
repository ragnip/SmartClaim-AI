package com.smartclaim.aireview.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Populated by the Phase 5 AI pipeline after a schema-validated, confidence-checked LLM response. */
@Entity
@Table(name = "ai_recommendations")
public class AiRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "claim_id", nullable = false)
    private UUID claimId;

    @Column(name = "claim_summary", columnDefinition = "text", nullable = false)
    private String claimSummary;

    @Column(name = "claim_category", nullable = false)
    private String claimCategory;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "missing_documents", columnDefinition = "jsonb", nullable = false)
    private List<String> missingDocuments;

    @Column(name = "fraud_risk_score", nullable = false, precision = 5, scale = 4)
    private BigDecimal fraudRiskScore;

    @Column(name = "fraud_risk_reason", columnDefinition = "text")
    private String fraudRiskReason;

    @Column(name = "recommended_action", nullable = false)
    private String recommendedAction;

    @Column(name = "confidence_score", nullable = false, precision = 5, scale = 4)
    private BigDecimal confidenceScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_response", columnDefinition = "jsonb")
    private Map<String, Object> rawResponse;

    @Column(name = "model_provider", nullable = false)
    private String modelProvider;

    @Column(name = "model_name", nullable = false)
    private String modelName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AiRecommendation() {
    }

    public AiRecommendation(UUID claimId, String claimSummary, String claimCategory, List<String> missingDocuments,
                             BigDecimal fraudRiskScore, String fraudRiskReason, String recommendedAction,
                             BigDecimal confidenceScore, Map<String, Object> rawResponse,
                             String modelProvider, String modelName) {
        this.claimId = claimId;
        this.claimSummary = claimSummary;
        this.claimCategory = claimCategory;
        this.missingDocuments = missingDocuments;
        this.fraudRiskScore = fraudRiskScore;
        this.fraudRiskReason = fraudRiskReason;
        this.recommendedAction = recommendedAction;
        this.confidenceScore = confidenceScore;
        this.rawResponse = rawResponse;
        this.modelProvider = modelProvider;
        this.modelName = modelName;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getClaimId() {
        return claimId;
    }

    public String getClaimSummary() {
        return claimSummary;
    }

    public String getClaimCategory() {
        return claimCategory;
    }

    public List<String> getMissingDocuments() {
        return missingDocuments;
    }

    public BigDecimal getFraudRiskScore() {
        return fraudRiskScore;
    }

    public String getFraudRiskReason() {
        return fraudRiskReason;
    }

    public String getRecommendedAction() {
        return recommendedAction;
    }

    public BigDecimal getConfidenceScore() {
        return confidenceScore;
    }

    public Map<String, Object> getRawResponse() {
        return rawResponse;
    }

    public String getModelProvider() {
        return modelProvider;
    }

    public String getModelName() {
        return modelName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
