package com.smartclaim.audit.event;

import com.smartclaim.audit.service.AuditEventService;
import com.smartclaim.common.events.AiReviewCompletedEvent;
import com.smartclaim.common.events.ClaimCreatedEvent;
import com.smartclaim.common.events.ClaimDecisionEvent;
import com.smartclaim.common.events.ClaimStatusUpdatedEvent;
import com.smartclaim.common.events.ClaimValidatedEvent;
import com.smartclaim.common.events.DocumentUploadedEvent;
import com.smartclaim.common.events.KafkaTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Records every claim lifecycle event as an immutable audit row. entityType is "CLAIM" for all
 * of these since each event is fundamentally about a claim's lifecycle, even document.uploaded.
 */
@Component
public class AuditEventListener {

    private final AuditEventService auditEventService;

    public AuditEventListener(AuditEventService auditEventService) {
        this.auditEventService = auditEventService;
    }

    @KafkaListener(topics = KafkaTopics.CLAIM_CREATED)
    public void onClaimCreated(ClaimCreatedEvent event) {
        auditEventService.record("CLAIM", UUID.fromString(event.claimId()), KafkaTopics.CLAIM_CREATED,
                UUID.fromString(event.customerId()), event);
    }

    @KafkaListener(topics = KafkaTopics.DOCUMENT_UPLOADED)
    public void onDocumentUploaded(DocumentUploadedEvent event) {
        auditEventService.record("CLAIM", UUID.fromString(event.claimId()), KafkaTopics.DOCUMENT_UPLOADED,
                UUID.fromString(event.uploadedBy()), event);
    }

    @KafkaListener(topics = KafkaTopics.CLAIM_VALIDATED)
    public void onClaimValidated(ClaimValidatedEvent event) {
        auditEventService.record("CLAIM", UUID.fromString(event.claimId()), KafkaTopics.CLAIM_VALIDATED, null, event);
    }

    @KafkaListener(topics = KafkaTopics.CLAIM_STATUS_UPDATED)
    public void onStatusUpdated(ClaimStatusUpdatedEvent event) {
        auditEventService.record("CLAIM", UUID.fromString(event.claimId()), KafkaTopics.CLAIM_STATUS_UPDATED,
                UUID.fromString(event.changedBy()), event);
    }

    @KafkaListener(topics = {KafkaTopics.CLAIM_APPROVED, KafkaTopics.CLAIM_REJECTED})
    public void onDecision(ClaimDecisionEvent event) {
        auditEventService.record("CLAIM", UUID.fromString(event.claimId()), "claim." + event.decision().toLowerCase(),
                UUID.fromString(event.decidedBy()), event);
    }

    @KafkaListener(topics = KafkaTopics.AI_REVIEW_COMPLETED)
    public void onAiReviewCompleted(AiReviewCompletedEvent event) {
        auditEventService.record("CLAIM", UUID.fromString(event.claimId()), KafkaTopics.AI_REVIEW_COMPLETED, null, event);
    }
}
