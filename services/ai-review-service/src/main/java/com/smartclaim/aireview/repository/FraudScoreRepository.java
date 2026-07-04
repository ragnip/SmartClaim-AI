package com.smartclaim.aireview.repository;

import com.smartclaim.aireview.entity.FraudScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FraudScoreRepository extends JpaRepository<FraudScore, UUID> {

    Optional<FraudScore> findFirstByClaimIdOrderByCreatedAtDesc(UUID claimId);
}
