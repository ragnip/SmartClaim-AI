package com.smartclaim.aireview.service;

import com.smartclaim.aireview.entity.AiRecommendation;
import com.smartclaim.aireview.entity.FraudScore;
import com.smartclaim.aireview.repository.AiRecommendationRepository;
import com.smartclaim.aireview.repository.FraudScoreRepository;
import com.smartclaim.common.web.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AiRecommendationService {

    private final AiRecommendationRepository aiRecommendationRepository;
    private final FraudScoreRepository fraudScoreRepository;

    public AiRecommendationService(AiRecommendationRepository aiRecommendationRepository,
                                    FraudScoreRepository fraudScoreRepository) {
        this.aiRecommendationRepository = aiRecommendationRepository;
        this.fraudScoreRepository = fraudScoreRepository;
    }

    @Transactional(readOnly = true)
    public AiRecommendation getLatestForClaim(UUID claimId) {
        return aiRecommendationRepository.findFirstByClaimIdOrderByCreatedAtDesc(claimId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No AI recommendation yet for claim " + claimId + " - it is produced once ai-review-service (Phase 5) processes the claim"));
    }

    @Transactional(readOnly = true)
    public FraudScore getLatestFraudScoreForClaim(UUID claimId) {
        return fraudScoreRepository.findFirstByClaimIdOrderByCreatedAtDesc(claimId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No fraud score yet for claim " + claimId + " - it is produced once ai-review-service (Phase 5) processes the claim"));
    }
}
