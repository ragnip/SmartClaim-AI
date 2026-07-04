package com.smartclaim.aireview.event;

import com.smartclaim.aireview.service.AiReviewOrchestrator;
import com.smartclaim.common.events.AiReviewRequestedEvent;
import com.smartclaim.common.events.KafkaTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AiReviewRequestListener {

    private final AiReviewOrchestrator orchestrator;

    public AiReviewRequestListener(AiReviewOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @KafkaListener(topics = KafkaTopics.AI_REVIEW_REQUESTED)
    public void handle(AiReviewRequestedEvent event) {
        orchestrator.process(UUID.fromString(event.claimId()), event.triggerReason());
    }
}
