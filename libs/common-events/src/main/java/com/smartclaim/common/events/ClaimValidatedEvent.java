package com.smartclaim.common.events;

import java.time.Instant;

/** Published by claim-service once all documents required by the claim's category are present. */
public record ClaimValidatedEvent(
        String claimId,
        boolean requiredDocsSatisfied,
        Instant occurredAt
) {
}
