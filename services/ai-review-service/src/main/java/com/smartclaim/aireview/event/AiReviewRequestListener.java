package com.smartclaim.aireview.event;

import com.smartclaim.common.events.AiReviewRequestedEvent;
import com.smartclaim.common.events.KafkaTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Confirms the Kafka plumbing for the AI pipeline is wired end to end. The actual analysis -
 * fetching the claim description/documents, calling the configured provider (or the mock
 * fallback), validating the JSON response against the confidence threshold, persisting
 * AiRecommendation/FraudScore, and publishing ai.review.completed (+ fraud.review.required if
 * risk is high) - is Phase 5. Deliberately left as a stub rather than faking a response: a
 * mocked "AI analysis" produced without the actual claim data would be dishonest output.
 */
@Component
public class AiReviewRequestListener {

    private static final Logger log = LoggerFactory.getLogger(AiReviewRequestListener.class);

    @KafkaListener(topics = KafkaTopics.AI_REVIEW_REQUESTED)
    public void handle(AiReviewRequestedEvent event) {
        log.info("Received AI review request for claim {} (trigger={}) - Phase 5 implements the actual analysis",
                event.claimId(), event.triggerReason());
    }
}
