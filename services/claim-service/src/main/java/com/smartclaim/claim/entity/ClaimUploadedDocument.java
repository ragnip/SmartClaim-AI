package com.smartclaim.claim.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * A local projection built purely from document.uploaded Kafka events (not a source of truth -
 * document-service owns the real document records). Lets claim-service decide when a claim's
 * required documents are satisfied without a synchronous cross-service call.
 */
@Entity
@Table(name = "claim_uploaded_document_types")
public class ClaimUploadedDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "claim_id", nullable = false)
    private UUID claimId;

    @Column(name = "document_type", nullable = false, length = 30)
    private String documentType;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    protected ClaimUploadedDocument() {
    }

    public ClaimUploadedDocument(UUID claimId, String documentType) {
        this.claimId = claimId;
        this.documentType = documentType;
    }

    @PrePersist
    void onCreate() {
        this.uploadedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getClaimId() {
        return claimId;
    }

    public String getDocumentType() {
        return documentType;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}
