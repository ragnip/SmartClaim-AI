package com.smartclaim.claim.event;

import com.smartclaim.claim.entity.Claim;
import com.smartclaim.claim.entity.ClaimStatus;
import com.smartclaim.common.events.AiReviewRequestedEvent;
import com.smartclaim.common.events.ClaimCreatedEvent;
import com.smartclaim.common.events.ClaimDecisionEvent;
import com.smartclaim.common.events.ClaimStatusUpdatedEvent;
import com.smartclaim.common.events.ClaimValidatedEvent;
import com.smartclaim.common.events.KafkaTopics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** All claim.* / ai.review.requested producer calls live here, keyed by claimId for per-claim ordering. */
@Component
public class ClaimEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public ClaimEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishClaimCreated(Claim claim) {
        String key = claim.getId().toString();
        var event = new ClaimCreatedEvent(
                key, claim.getClaimNumber(), claim.getCustomerId().toString(),
                claim.getCategory().getId().toString(), claim.getClaimAmount(), Instant.now());
        kafkaTemplate.send(KafkaTopics.CLAIM_CREATED, key, event);
    }

    public void publishClaimValidated(Claim claim) {
        String key = claim.getId().toString();
        kafkaTemplate.send(KafkaTopics.CLAIM_VALIDATED, key, new ClaimValidatedEvent(key, true, Instant.now()));
    }

    public void publishAiReviewRequested(Claim claim, String triggerReason) {
        String key = claim.getId().toString();
        kafkaTemplate.send(KafkaTopics.AI_REVIEW_REQUESTED, key,
                new AiReviewRequestedEvent(key, triggerReason, Instant.now()));
    }

    public void publishClaimStatusUpdated(Claim claim, ClaimStatus previousStatus, UUID changedBy) {
        String key = claim.getId().toString();
        var event = new ClaimStatusUpdatedEvent(
                key,
                previousStatus == null ? null : previousStatus.name(),
                claim.getStatus().name(),
                changedBy.toString(),
                claim.getCustomerId().toString(),
                Instant.now());
        kafkaTemplate.send(KafkaTopics.CLAIM_STATUS_UPDATED, key, event);
    }

    /** Only call for a terminal APPROVED/REJECTED transition - publishes to claim.approved or claim.rejected. */
    public void publishClaimDecision(Claim claim, UUID decidedBy, String reason) {
        String key = claim.getId().toString();
        var event = new ClaimDecisionEvent(
                key, claim.getStatus().name(), decidedBy.toString(), reason, claim.getCustomerId().toString(), Instant.now());
        String topic = claim.getStatus() == ClaimStatus.APPROVED ? KafkaTopics.CLAIM_APPROVED : KafkaTopics.CLAIM_REJECTED;
        kafkaTemplate.send(topic, key, event);
    }
}
