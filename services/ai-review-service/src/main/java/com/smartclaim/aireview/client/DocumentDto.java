package com.smartclaim.aireview.client;

/** Only the field ai-review-service actually needs from document-service's ClaimDocumentResponse. */
public record DocumentDto(String documentType) {
}
