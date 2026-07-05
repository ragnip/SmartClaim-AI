package com.smartclaim.aireview.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartclaim.aireview.ai.AiAnalysisRequest;
import com.smartclaim.aireview.ai.AiAnalysisResult;
import com.smartclaim.aireview.ai.AiClient;
import com.smartclaim.aireview.ai.AiResponseValidator;
import com.smartclaim.aireview.ai.InvalidAiResponseException;
import com.smartclaim.aireview.client.ClaimContext;
import com.smartclaim.aireview.client.ClaimContextClient;
import com.smartclaim.aireview.client.DocumentContextClient;
import com.smartclaim.aireview.config.AiProperties;
import com.smartclaim.aireview.entity.AiRecommendation;
import com.smartclaim.aireview.entity.FraudScore;
import com.smartclaim.aireview.entity.ReviewRule;
import com.smartclaim.aireview.event.AiReviewEventPublisher;
import com.smartclaim.aireview.repository.AiRecommendationRepository;
import com.smartclaim.aireview.repository.FraudScoreRepository;
import com.smartclaim.aireview.repository.ReviewRuleRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Runs the full AI review pipeline for one claim: fetch context (cross-service), call the
 * configured provider, validate the response, apply the confidence threshold / fallback rule,
 * persist the result, and publish ai.review.completed (+ fraud.review.required if risk is high).
 */
@Service
public class AiReviewOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(AiReviewOrchestrator.class);

    private static final BigDecimal HIGH_RISK_THRESHOLD = BigDecimal.valueOf(0.7);
    private static final BigDecimal MEDIUM_RISK_THRESHOLD = BigDecimal.valueOf(0.4);
    private static final String DEFAULT_FALLBACK_ACTION = "MANUAL_REVIEW";

    private final ClaimContextClient claimContextClient;
    private final DocumentContextClient documentContextClient;
    private final Map<String, AiClient> aiClients;
    private final AiProperties aiProperties;
    private final AiResponseValidator validator;
    private final ReviewRuleRepository reviewRuleRepository;
    private final AiRecommendationRepository aiRecommendationRepository;
    private final FraudScoreRepository fraudScoreRepository;
    private final AiReviewEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    public AiReviewOrchestrator(ClaimContextClient claimContextClient,
                                DocumentContextClient documentContextClient,
                                Map<String, AiClient> aiClients,
                                AiProperties aiProperties,
                                AiResponseValidator validator,
                                ReviewRuleRepository reviewRuleRepository,
                                AiRecommendationRepository aiRecommendationRepository,
                                FraudScoreRepository fraudScoreRepository,
                                AiReviewEventPublisher eventPublisher,
                                ObjectMapper objectMapper,
                                MeterRegistry meterRegistry) {
        this.claimContextClient = claimContextClient;
        this.documentContextClient = documentContextClient;
        this.aiClients = aiClients;
        this.aiProperties = aiProperties;
        this.validator = validator;
        this.reviewRuleRepository = reviewRuleRepository;
        this.aiRecommendationRepository = aiRecommendationRepository;
        this.fraudScoreRepository = fraudScoreRepository;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public void process(UUID claimId, String triggerReason) {
        ClaimContext context = claimContextClient.fetchClaim(claimId);
        List<String> uploadedTypes = documentContextClient.fetchUploadedDocumentTypes(claimId);
        List<String> missingDocuments = context.requiredDocuments().stream()
                .filter(required -> !uploadedTypes.contains(required))
                .toList();

        AiAnalysisRequest request = new AiAnalysisRequest(context.description(), context.categoryName(), context.claimAmount());
        AiClient client = aiClients.getOrDefault(aiProperties.getProvider(), aiClients.get("mock"));

        AiAnalysisResult result;
        Timer.Sample timerSample = Timer.start(meterRegistry);
        try {
            result = client.analyze(request);
            validator.validate(result);
        } catch (InvalidAiResponseException ex) {
            log.warn("AI analysis for claim {} failed ({}) - falling back to manual review", claimId, ex.getMessage());
            result = fallbackResult(ex.getMessage());
        } finally {
            timerSample.stop(meterRegistry.timer("smartclaim.ai.analysis.duration", "provider", aiProperties.getProvider()));
        }

        String finalAction = result.recommendedAction();
        if (result.confidenceScore().compareTo(aiProperties.getConfidenceThreshold()) < 0) {
            finalAction = applyFallbackRule();
        }

        Map<String, Object> rawResponse = objectMapper.convertValue(result, new TypeReference<Map<String, Object>>() {
        });

        aiRecommendationRepository.save(new AiRecommendation(
                claimId, result.claimSummary(), result.claimCategory(), missingDocuments,
                result.fraudRiskScore(), result.fraudRiskReason(), finalAction, result.confidenceScore(),
                rawResponse, aiProperties.getProvider(), modelNameFor(aiProperties.getProvider())
        ));

        fraudScoreRepository.save(new FraudScore(
                claimId, result.fraudRiskScore(), riskLevelFor(result.fraudRiskScore()), result.fraudRiskReason()
        ));

        eventPublisher.publishAiReviewCompleted(claimId, result.claimSummary(), result.claimCategory(),
                missingDocuments, result.fraudRiskScore(), result.confidenceScore(), finalAction);

        if (result.fraudRiskScore().compareTo(aiProperties.getFraudRiskThreshold()) >= 0) {
            eventPublisher.publishFraudReviewRequired(claimId, result.fraudRiskScore(), result.fraudRiskReason());
        }
    }

    private String applyFallbackRule() {
        return reviewRuleRepository.findByActiveTrue().stream()
                .findFirst()
                .map(ReviewRule::getFallbackAction)
                .orElse(DEFAULT_FALLBACK_ACTION);
    }

    private AiAnalysisResult fallbackResult(String reason) {
        return new AiAnalysisResult(
                "AI analysis was unavailable for this claim - routed for manual review.",
                "UNKNOWN",
                BigDecimal.ZERO,
                "AI response validation failed: " + reason,
                DEFAULT_FALLBACK_ACTION,
                BigDecimal.ZERO
        );
    }

    private String riskLevelFor(BigDecimal score) {
        if (score.compareTo(HIGH_RISK_THRESHOLD) >= 0) {
            return "HIGH";
        }
        if (score.compareTo(MEDIUM_RISK_THRESHOLD) >= 0) {
            return "MEDIUM";
        }
        return "LOW";
    }

    private String modelNameFor(String provider) {
        return switch (provider) {
            case "anthropic" -> aiProperties.getAnthropicModel();
            case "openai" -> aiProperties.getOpenaiModel();
            default -> "mock-v1";
        };
    }
}
