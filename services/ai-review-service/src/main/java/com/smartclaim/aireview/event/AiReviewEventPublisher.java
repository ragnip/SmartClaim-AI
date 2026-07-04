package com.smartclaim.aireview.event;

import com.smartclaim.common.events.AiReviewCompletedEvent;
import com.smartclaim.common.events.FraudReviewRequiredEvent;
import com.smartclaim.common.events.KafkaTopics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class AiReviewEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public AiReviewEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishAiReviewCompleted(UUID claimId, String claimSummary, String claimCategory,
                                          List<String> missingDocuments, BigDecimal fraudRiskScore,
                                          BigDecimal confidenceScore, String recommendedAction) {
        String key = claimId.toString();
        var event = new AiReviewCompletedEvent(
                key, claimSummary, claimCategory, missingDocuments, fraudRiskScore, confidenceScore,
                recommendedAction, Instant.now());
        kafkaTemplate.send(KafkaTopics.AI_REVIEW_COMPLETED, key, event);
    }

    public void publishFraudReviewRequired(UUID claimId, BigDecimal fraudRiskScore, String fraudRiskReason) {
        String key = claimId.toString();
        var event = new FraudReviewRequiredEvent(key, fraudRiskScore, fraudRiskReason, Instant.now());
        kafkaTemplate.send(KafkaTopics.FRAUD_REVIEW_REQUIRED, key, event);
    }
}
