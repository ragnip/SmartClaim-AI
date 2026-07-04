package com.smartclaim.aireview.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fraud_scores")
public class FraudScore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "claim_id", nullable = false)
    private UUID claimId;

    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal score;

    @Column(name = "risk_level", nullable = false, length = 20)
    private String riskLevel;

    @Column(columnDefinition = "text")
    private String reasoning;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FraudScore() {
    }

    public FraudScore(UUID claimId, BigDecimal score, String riskLevel, String reasoning) {
        this.claimId = claimId;
        this.score = score;
        this.riskLevel = riskLevel;
        this.reasoning = reasoning;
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

    public BigDecimal getScore() {
        return score;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public String getReasoning() {
        return reasoning;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
