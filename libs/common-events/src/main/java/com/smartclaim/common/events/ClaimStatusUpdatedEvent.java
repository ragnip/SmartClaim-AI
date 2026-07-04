package com.smartclaim.common.events;

import java.time.Instant;

/** Published by claim-service on every status transition; drives Redis cache invalidation and the audit trail. */
public record ClaimStatusUpdatedEvent(
        String claimId,
        String previousStatus,
        String newStatus,
        String changedBy,
        Instant occurredAt
) {
}
