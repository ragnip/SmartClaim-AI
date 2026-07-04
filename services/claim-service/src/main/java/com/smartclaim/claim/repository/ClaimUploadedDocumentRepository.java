package com.smartclaim.claim.repository;

import com.smartclaim.claim.entity.ClaimUploadedDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimUploadedDocumentRepository extends JpaRepository<ClaimUploadedDocument, UUID> {

    List<ClaimUploadedDocument> findByClaimId(UUID claimId);
}
