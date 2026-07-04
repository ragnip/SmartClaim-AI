package com.smartclaim.audit.dto;

import com.smartclaim.audit.entity.AuditEvent;

import java.time.Instant;
import java.util.Map;

public record AuditEventResponse(
        String id,
        String entityType,
        String entityId,
        String eventType,
        String actorId,
        Map<String, Object> payload,
        Instant createdAt
) {

    public static AuditEventResponse from(AuditEvent e) {
        return new AuditEventResponse(
                e.getId().toString(),
                e.getEntityType(),
                e.getEntityId().toString(),
                e.getEventType(),
                e.getActorId() == null ? null : e.getActorId().toString(),
                e.getPayload(),
                e.getCreatedAt()
        );
    }
}
