package com.smartclaim.common.events;

import java.time.Instant;

/** Published by document-service after a claim document is persisted to S3/MinIO. */
public record DocumentUploadedEvent(
        String claimId,
        String documentId,
        String documentType,
        String s3Key,
        String uploadedBy,
        Instant occurredAt
) {
}
