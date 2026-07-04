package com.smartclaim.claim.event;

import com.smartclaim.claim.service.ClaimService;
import com.smartclaim.common.events.DocumentUploadedEvent;
import com.smartclaim.common.events.KafkaTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class DocumentUploadedListener {

    private final ClaimService claimService;

    public DocumentUploadedListener(ClaimService claimService) {
        this.claimService = claimService;
    }

    @KafkaListener(topics = KafkaTopics.DOCUMENT_UPLOADED)
    public void handle(DocumentUploadedEvent event) {
        claimService.handleDocumentUploaded(UUID.fromString(event.claimId()), event.documentType());
    }
}
