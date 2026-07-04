package com.smartclaim.document.service;

import com.smartclaim.common.web.ResourceNotFoundException;
import com.smartclaim.document.config.StorageProperties;
import com.smartclaim.document.entity.ClaimDocument;
import com.smartclaim.document.entity.DocumentType;
import com.smartclaim.document.event.DocumentEventPublisher;
import com.smartclaim.document.repository.ClaimDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private static final Duration DOWNLOAD_URL_TTL = Duration.ofMinutes(15);

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final StorageProperties storageProperties;
    private final ClaimDocumentRepository claimDocumentRepository;
    private final DocumentEventPublisher eventPublisher;

    public DocumentStorageService(S3Client s3Client, S3Presigner s3Presigner,
                                   StorageProperties storageProperties,
                                   ClaimDocumentRepository claimDocumentRepository,
                                   DocumentEventPublisher eventPublisher) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.storageProperties = storageProperties;
        this.claimDocumentRepository = claimDocumentRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ClaimDocument upload(UUID claimId, DocumentType documentType, MultipartFile file, UUID uploadedBy) {
        String key = "claims/%s/%s/%s-%s".formatted(claimId, documentType, UUID.randomUUID(), file.getOriginalFilename());

        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(storageProperties.getBucket())
                            .key(key)
                            .contentType(file.getContentType())
                            .build(),
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize())
            );
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read uploaded file", e);
        }

        ClaimDocument document = new ClaimDocument(
                claimId, documentType, storageProperties.getBucket(), key,
                file.getOriginalFilename(), file.getContentType(), file.getSize(), uploadedBy
        );
        ClaimDocument saved = claimDocumentRepository.save(document);
        eventPublisher.publishDocumentUploaded(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<ClaimDocument> listForClaim(UUID claimId) {
        return claimDocumentRepository.findByClaimIdOrderByUploadedAtDesc(claimId);
    }

    @Transactional(readOnly = true)
    public ClaimDocument getById(UUID id) {
        return claimDocumentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document " + id + " not found"));
    }

    public String generatePresignedDownloadUrl(ClaimDocument document) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(document.getS3Bucket())
                .key(document.getS3Key())
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(DOWNLOAD_URL_TTL)
                .getObjectRequest(getObjectRequest)
                .build();

        PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(presignRequest);
        return presigned.url().toString();
    }

    public Instant downloadUrlExpiresAt() {
        return Instant.now().plus(DOWNLOAD_URL_TTL);
    }
}
