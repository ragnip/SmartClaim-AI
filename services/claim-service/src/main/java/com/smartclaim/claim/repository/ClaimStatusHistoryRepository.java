package com.smartclaim.claim.repository;

import com.smartclaim.claim.entity.ClaimStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimStatusHistoryRepository extends JpaRepository<ClaimStatusHistory, UUID> {

    List<ClaimStatusHistory> findByClaim_IdOrderByCreatedAtAsc(UUID claimId);
}
