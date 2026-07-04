package com.smartclaim.common.events;

import java.time.Instant;

/**
 * Published by claim-service on analyst decision.
 * decision is "APPROVED" (topic claim.approved) or "REJECTED" (topic claim.rejected) -
 * the producer picks the topic based on this field, so both events share one payload shape.
 */
public record ClaimDecisionEvent(
        String claimId,
        String decision,
        String decidedBy,
        String reason,
        String customerId,
        Instant occurredAt
) {
}
