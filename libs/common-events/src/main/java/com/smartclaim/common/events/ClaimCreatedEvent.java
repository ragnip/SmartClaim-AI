package com.smartclaim.common.events;

import java.math.BigDecimal;
import java.time.Instant;

/** Published by claim-service when a customer submits a new claim. */
public record ClaimCreatedEvent(
        String claimId,
        String claimNumber,
        String customerId,
        String categoryId,
        BigDecimal claimAmount,
        Instant occurredAt
) {
}
