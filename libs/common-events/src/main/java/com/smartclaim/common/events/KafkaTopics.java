package com.smartclaim.common.events;

/**
 * Canonical Kafka topic names shared by every producer/consumer in the platform.
 * Keeping these as constants avoids typo drift between services (see docs/kafka-events.md).
 */
public final class KafkaTopics {

    public static final String CLAIM_CREATED = "claim.created";
    public static final String DOCUMENT_UPLOADED = "document.uploaded";
    public static final String CLAIM_VALIDATED = "claim.validated";
    public static final String AI_REVIEW_REQUESTED = "ai.review.requested";
    public static final String AI_REVIEW_COMPLETED = "ai.review.completed";
    public static final String FRAUD_REVIEW_REQUIRED = "fraud.review.required";
    public static final String CLAIM_APPROVED = "claim.approved";
    public static final String CLAIM_REJECTED = "claim.rejected";
    public static final String CLAIM_STATUS_UPDATED = "claim.status.updated";
    public static final String AUDIT_EVENT_CREATED = "audit.event.created";
    public static final String NOTIFICATION_REQUESTED = "notification.requested";

    private KafkaTopics() {
    }
}
