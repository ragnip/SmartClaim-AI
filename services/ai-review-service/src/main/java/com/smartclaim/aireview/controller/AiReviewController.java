package com.smartclaim.aireview.controller;

import com.smartclaim.aireview.dto.AiRecommendationResponse;
import com.smartclaim.aireview.dto.FraudScoreResponse;
import com.smartclaim.aireview.service.AiRecommendationService;
import com.smartclaim.common.web.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@PreAuthorize("hasAnyRole('CLAIMS_ANALYST', 'MANAGER', 'ADMIN')")
public class AiReviewController {

    private final AiRecommendationService aiRecommendationService;

    public AiReviewController(AiRecommendationService aiRecommendationService) {
        this.aiRecommendationService = aiRecommendationService;
    }

    @GetMapping("/api/ai-review/claims/{claimId}")
    public ApiResponse<AiRecommendationResponse> getRecommendation(@PathVariable UUID claimId) {
        return ApiResponse.ok(AiRecommendationResponse.from(aiRecommendationService.getLatestForClaim(claimId)));
    }

    @GetMapping("/api/ai-review/claims/{claimId}/fraud-score")
    public ApiResponse<FraudScoreResponse> getFraudScore(@PathVariable UUID claimId) {
        return ApiResponse.ok(FraudScoreResponse.from(aiRecommendationService.getLatestFraudScoreForClaim(claimId)));
    }
}
