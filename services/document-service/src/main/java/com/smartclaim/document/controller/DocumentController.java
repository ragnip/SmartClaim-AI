package com.smartclaim.document.controller;

import com.smartclaim.common.web.ApiResponse;
import com.smartclaim.document.dto.ClaimDocumentResponse;
import com.smartclaim.document.dto.DownloadUrlResponse;
import com.smartclaim.document.entity.ClaimDocument;
import com.smartclaim.document.entity.DocumentType;
import com.smartclaim.document.service.DocumentStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * NOTE: this does not verify the caller actually owns claimId - that check requires a
 * service-to-service call to claim-service (or an event-carried denormalized copy of
 * claim ownership here) and is deferred to a later phase. For now, authorization is
 * role-based only.
 */
@RestController
public class DocumentController {

    private final DocumentStorageService documentStorageService;

    public DocumentController(DocumentStorageService documentStorageService) {
        this.documentStorageService = documentStorageService;
    }

    @PostMapping("/api/documents/claims/{claimId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIMS_ANALYST', 'MANAGER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ClaimDocumentResponse> upload(@PathVariable UUID claimId,
                                                      @RequestParam DocumentType documentType,
                                                      @RequestParam("file") MultipartFile file,
                                                      Authentication authentication) {
        UUID uploadedBy = UUID.fromString(authentication.getName());
        ClaimDocument saved = documentStorageService.upload(claimId, documentType, file, uploadedBy);
        return ApiResponse.ok(ClaimDocumentResponse.from(saved));
    }

    @GetMapping("/api/documents/claims/{claimId}")
    public ApiResponse<List<ClaimDocumentResponse>> listForClaim(@PathVariable UUID claimId) {
        return ApiResponse.ok(documentStorageService.listForClaim(claimId).stream()
                .map(ClaimDocumentResponse::from)
                .toList());
    }

    @GetMapping("/api/documents/{id}/download-url")
    public ApiResponse<DownloadUrlResponse> downloadUrl(@PathVariable UUID id) {
        ClaimDocument document = documentStorageService.getById(id);
        String url = documentStorageService.generatePresignedDownloadUrl(document);
        return ApiResponse.ok(new DownloadUrlResponse(url, documentStorageService.downloadUrlExpiresAt()));
    }
}
