package com.smartclaim.notification.event;

import com.smartclaim.common.events.ClaimDecisionEvent;
import com.smartclaim.common.events.ClaimStatusUpdatedEvent;
import com.smartclaim.common.events.KafkaTopics;
import com.smartclaim.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * fraud.review.required and notification.requested are intentionally not consumed here yet:
 * fraud.review.required needs an analyst-assignment-aware recipient (no clear target until a
 * claim is assigned), and nothing publishes notification.requested yet (see docs/kafka-events.md).
 */
@Component
public class ClaimEventListener {

    private final NotificationService notificationService;

    public ClaimEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = KafkaTopics.CLAIM_STATUS_UPDATED)
    public void onStatusUpdated(ClaimStatusUpdatedEvent event) {
        notificationService.notifyStatusChange(event);
    }

    @KafkaListener(topics = {KafkaTopics.CLAIM_APPROVED, KafkaTopics.CLAIM_REJECTED})
    public void onDecision(ClaimDecisionEvent event) {
        notificationService.notifyDecision(event);
    }
}
