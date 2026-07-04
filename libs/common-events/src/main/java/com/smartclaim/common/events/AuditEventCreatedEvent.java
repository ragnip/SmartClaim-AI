package com.smartclaim.common.events;

import java.time.Instant;

/** Published by audit-service after it durably records an incoming domain event; reserved for future downstream analytics consumers. */
public record AuditEventCreatedEvent(
        String entityType,
        String entityId,
        String eventType,
        String actorId,
        String payloadJson,
        Instant occurredAt
) {
}
