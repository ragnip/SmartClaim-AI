package com.smartclaim.notification.service;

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
     * Creates and immediately marks-sent an IN_APP notification. Real email/SMS delivery
     * (and the automatic notifications driven by claim.status.updated etc.) land in Phase 4
     * once the Kafka consumers exist; this endpoint covers the analyst's ad-hoc
     * "request missing documents" action today.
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
}
