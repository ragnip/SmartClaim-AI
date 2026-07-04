package com.smartclaim.notification.service;

import com.smartclaim.common.events.ClaimDecisionEvent;
import com.smartclaim.common.events.ClaimStatusUpdatedEvent;
import com.smartclaim.notification.dto.RequestDocumentsRequest;
import com.smartclaim.notification.entity.Notification;
import com.smartclaim.notification.entity.NotificationChannel;
import com.smartclaim.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional(readOnly = true)
    public List<Notification> listMine(UUID recipientUserId) {
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(recipientUserId);
    }

    /**
     * Creates and immediately marks-sent an IN_APP notification. Real email/SMS delivery is a
     * future enhancement; this endpoint covers the analyst's ad-hoc "request missing documents"
     * action, which is a direct synchronous write rather than a Kafka round-trip since it has a
     * single, already-known recipient.
     */
    @Transactional
    public Notification requestDocuments(RequestDocumentsRequest request) {
        Notification notification = new Notification(
                request.recipientUserId(),
                request.claimId(),
                NotificationChannel.IN_APP,
                "Additional documents required",
                request.message()
        );
        notification.markSent();
        return notificationRepository.save(notification);
    }

    @Transactional
    public void notifyStatusChange(ClaimStatusUpdatedEvent event) {
        Notification notification = new Notification(
                UUID.fromString(event.customerId()),
                UUID.fromString(event.claimId()),
                NotificationChannel.IN_APP,
                "Claim status updated",
                "Your claim status changed from " + event.previousStatus() + " to " + event.newStatus()
        );
        notification.markSent();
        notificationRepository.save(notification);
    }

    @Transactional
    public void notifyDecision(ClaimDecisionEvent event) {
        String message = "Your claim was " + event.decision()
                + (event.reason() == null || event.reason().isBlank() ? "" : ": " + event.reason());
        Notification notification = new Notification(
                UUID.fromString(event.customerId()),
                UUID.fromString(event.claimId()),
                NotificationChannel.IN_APP,
                "Claim decision",
                message
        );
        notification.markSent();
        notificationRepository.save(notification);
    }
}
