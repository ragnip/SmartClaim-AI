package com.smartclaim.notification.dto;

import com.smartclaim.notification.entity.Notification;

import java.time.Instant;

public record NotificationResponse(
        String id,
        String claimId,
        String channel,
        String subject,
        String message,
        String status,
        Instant createdAt,
        Instant sentAt
) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId().toString(),
                n.getClaimId() == null ? null : n.getClaimId().toString(),
                n.getChannel().name(),
                n.getSubject(),
                n.getMessage(),
                n.getStatus().name(),
                n.getCreatedAt(),
                n.getSentAt()
        );
    }
}
