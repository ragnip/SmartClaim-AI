package com.smartclaim.document.event;

import com.smartclaim.common.events.DocumentUploadedEvent;
import com.smartclaim.common.events.KafkaTopics;
import com.smartclaim.document.entity.ClaimDocument;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class DocumentEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public DocumentEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishDocumentUploaded(ClaimDocument document) {
        String key = document.getClaimId().toString();
        var event = new DocumentUploadedEvent(
                key,
                document.getId().toString(),
                document.getDocumentType().name(),
                document.getS3Key(),
                document.getUploadedBy().toString(),
                Instant.now()
        );
        kafkaTemplate.send(KafkaTopics.DOCUMENT_UPLOADED, key, event);
    }
}
