package com.smartclaim.common.events;

import java.time.Instant;

/**
 * Published by claim-service to trigger ai-review-service.
 * triggerReason is "AUTO_VALIDATION" for the automatic post-validation trigger,
 * or "MANUAL_RETRIGGER" when an analyst asks for a fresh review via the API.
 */
public record AiReviewRequestedEvent(
        String claimId,
        String triggerReason,
        Instant occurredAt
) {
}
