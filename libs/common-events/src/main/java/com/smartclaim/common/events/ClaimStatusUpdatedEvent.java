package com.smartclaim.common.events;

import java.time.Instant;

/**
 * Published by claim-service on every status transition; drives Redis cache invalidation and the audit trail.
 * Carries customerId so notification-service can address the customer without a cross-service lookup.
 */
public record ClaimStatusUpdatedEvent(
        String claimId,
        String previousStatus,
        String newStatus,
        String changedBy,
        String customerId,
        Instant occurredAt
) {
}
