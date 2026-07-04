package com.smartclaim.common.events;

import java.time.Instant;
import java.util.Map;

/** Published for ad-hoc notifications (e.g. "please upload the missing invoice") outside the normal status-change flow. */
public record NotificationRequestedEvent(
        String recipientUserId,
        String claimId,
        String channel,
        String template,
        Map<String, String> templateParams,
        Instant occurredAt
) {
}
