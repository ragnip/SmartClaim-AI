package com.smartclaim.aireview.repository;

import com.smartclaim.aireview.entity.AiRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AiRecommendationRepository extends JpaRepository<AiRecommendation, UUID> {

    Optional<AiRecommendation> findFirstByClaimIdOrderByCreatedAtDesc(UUID claimId);
}
