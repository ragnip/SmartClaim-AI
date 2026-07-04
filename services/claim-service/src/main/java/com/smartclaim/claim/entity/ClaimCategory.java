package com.smartclaim.claim.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "claim_categories")
public class ClaimCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    /**
     * Document types a claim in this category must have before it can be marked VALIDATED
     * (see ClaimService.checkAndValidate). Stored as native jsonb via Hibernate 6's built-in
     * JSON mapping - no extra library needed.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "required_documents", columnDefinition = "jsonb", nullable = false)
    private List<String> requiredDocuments = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ClaimCategory() {
    }

    public ClaimCategory(String name, List<String> requiredDocuments) {
        this.name = name;
        this.requiredDocuments = requiredDocuments;
    }

    @jakarta.persistence.PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<String> getRequiredDocuments() {
        return requiredDocuments;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setRequiredDocuments(List<String> requiredDocuments) {
        this.requiredDocuments = requiredDocuments;
    }
}
