package com.smartclaim.document.dto;

import com.smartclaim.document.entity.ClaimDocument;

import java.time.Instant;

public record ClaimDocumentResponse(
        String id,
        String claimId,
        String documentType,
        String originalFilename,
        String contentType,
        long sizeBytes,
        String uploadedBy,
        Instant uploadedAt
) {

    public static ClaimDocumentResponse from(ClaimDocument document) {
        return new ClaimDocumentResponse(
                document.getId().toString(),
                document.getClaimId().toString(),
                document.getDocumentType().name(),
                document.getOriginalFilename(),
                document.getContentType(),
                document.getSizeBytes(),
                document.getUploadedBy().toString(),
                document.getUploadedAt()
        );
    }
}
