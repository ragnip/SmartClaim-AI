package com.smartclaim.claim.event;

import com.smartclaim.claim.service.ClaimService;
import com.smartclaim.common.events.AiReviewCompletedEvent;
import com.smartclaim.common.events.KafkaTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AiReviewCompletedListener {

    private final ClaimService claimService;

    public AiReviewCompletedListener(ClaimService claimService) {
        this.claimService = claimService;
    }

    @KafkaListener(topics = KafkaTopics.AI_REVIEW_COMPLETED)
    public void handle(AiReviewCompletedEvent event) {
        claimService.handleAiReviewCompleted(UUID.fromString(event.claimId()));
    }
}
