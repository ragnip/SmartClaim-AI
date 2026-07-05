package com.smartclaim.aireview.service;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.smartclaim.aireview.repository.AiRecommendationRepository;
import com.smartclaim.aireview.repository.FraudScoreRepository;
import com.smartclaim.aireview.repository.ReviewRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiReviewOrchestratorTest {

    @Mock
    private ClaimContextClient claimContextClient;

    @Mock
    private DocumentContextClient documentContextClient;

    @Mock
    private AiClient aiClient;

    @Mock
    private ReviewRuleRepository reviewRuleRepository;

    @Mock
    private AiRecommendationRepository aiRecommendationRepository;

    @Mock
    private FraudScoreRepository fraudScoreRepository;

    @Mock
    private AiReviewEventPublisher eventPublisher;

    private AiReviewOrchestrator orchestrator;
    private UUID claimId;

    @BeforeEach
    void setUp() {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setProvider("mock");
        aiProperties.setConfidenceThreshold(new BigDecimal("0.65"));
        aiProperties.setFraudRiskThreshold(new BigDecimal("0.70"));

        orchestrator = new AiReviewOrchestrator(
                claimContextClient, documentContextClient, Map.of("mock", aiClient), aiProperties,
                new AiResponseValidator(), reviewRuleRepository, aiRecommendationRepository, fraudScoreRepository,
                eventPublisher, new ObjectMapper(), new SimpleMeterRegistry());

        claimId = UUID.randomUUID();
        when(claimContextClient.fetchClaim(claimId)).thenReturn(
                new ClaimContext("desc", "Auto", new BigDecimal("1000"), List.of("CLAIM_FORM", "POLICE_REPORT")));
        when(documentContextClient.fetchUploadedDocumentTypes(claimId)).thenReturn(List.of("CLAIM_FORM"));
    }

    @Test
    void process_persistsRecommendationAndComputesMissingDocuments_whenResponseIsValid() {
        when(aiClient.analyze(any())).thenReturn(
                new AiAnalysisResult("summary", "Auto", new BigDecimal("0.2"), "low risk", "APPROVE_RECOMMENDED", new BigDecimal("0.9")));

        orchestrator.process(claimId, "AUTO_VALIDATION");

        ArgumentCaptor<AiRecommendation> captor = ArgumentCaptor.forClass(AiRecommendation.class);
        verify(aiRecommendationRepository).save(captor.capture());
        assertThat(captor.getValue().getMissingDocuments()).containsExactly("POLICE_REPORT");
        assertThat(captor.getValue().getRecommendedAction()).isEqualTo("APPROVE_RECOMMENDED");

        verify(fraudScoreRepository).save(any(FraudScore.class));
        verify(eventPublisher).publishAiReviewCompleted(
                claimId, "summary", "Auto", List.of("POLICE_REPORT"), new BigDecimal("0.2"), new BigDecimal("0.9"), "APPROVE_RECOMMENDED");
        verify(eventPublisher, never()).publishFraudReviewRequired(any(), any(), any());
    }

    @Test
    void process_appliesReviewRuleFallback_whenConfidenceBelowThreshold() {
        when(aiClient.analyze(any())).thenReturn(
                new AiAnalysisResult("summary", "Auto", new BigDecimal("0.2"), "low risk", "APPROVE_RECOMMENDED", new BigDecimal("0.5")));
        when(reviewRuleRepository.findByActiveTrue())
                .thenReturn(List.of(new ReviewRule("low-confidence", "confidenceScore < 0.65", "ROUTE_TO_MANUAL_REVIEW", true)));

        orchestrator.process(claimId, "AUTO_VALIDATION");

        ArgumentCaptor<AiRecommendation> captor = ArgumentCaptor.forClass(AiRecommendation.class);
        verify(aiRecommendationRepository).save(captor.capture());
        assertThat(captor.getValue().getRecommendedAction()).isEqualTo("ROUTE_TO_MANUAL_REVIEW");
    }

    @Test
    void process_fallsBackToManualReview_whenAiClientFails() {
        when(aiClient.analyze(any())).thenThrow(new InvalidAiResponseException("provider unreachable"));

        orchestrator.process(claimId, "AUTO_VALIDATION");

        ArgumentCaptor<AiRecommendation> captor = ArgumentCaptor.forClass(AiRecommendation.class);
        verify(aiRecommendationRepository).save(captor.capture());
        assertThat(captor.getValue().getRecommendedAction()).isEqualTo("MANUAL_REVIEW");
        assertThat(captor.getValue().getConfidenceScore()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void process_publishesFraudReviewRequired_whenRiskAboveThreshold() {
        when(aiClient.analyze(any())).thenReturn(
                new AiAnalysisResult("summary", "Auto", new BigDecimal("0.85"), "high risk", "ESCALATE_TO_SIU", new BigDecimal("0.9")));

        orchestrator.process(claimId, "AUTO_VALIDATION");

        verify(eventPublisher).publishFraudReviewRequired(claimId, new BigDecimal("0.85"), "high risk");
    }
}
