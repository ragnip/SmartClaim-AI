package com.smartclaim.claim.service;

import com.smartclaim.claim.dto.CreateClaimRequest;
import com.smartclaim.claim.dto.DecisionRequest;
import com.smartclaim.claim.entity.Claim;
import com.smartclaim.claim.entity.ClaimCategory;
import com.smartclaim.claim.entity.ClaimStatus;
import com.smartclaim.claim.entity.ClaimStatusHistory;
import com.smartclaim.claim.entity.ClaimUploadedDocument;
import com.smartclaim.claim.event.ClaimEventPublisher;
import com.smartclaim.claim.exception.InvalidClaimStatusTransitionException;
import com.smartclaim.claim.repository.ClaimCategoryRepository;
import com.smartclaim.claim.repository.ClaimRepository;
import com.smartclaim.claim.repository.ClaimStatusHistoryRepository;
import com.smartclaim.claim.repository.ClaimUploadedDocumentRepository;
import com.smartclaim.common.web.ResourceNotFoundException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private ClaimCategoryRepository claimCategoryRepository;

    @Mock
    private ClaimStatusHistoryRepository statusHistoryRepository;

    @Mock
    private ClaimUploadedDocumentRepository uploadedDocumentRepository;

    @Mock
    private ClaimEventPublisher eventPublisher;

    @Mock
    private CacheManager cacheManager;

    private ClaimService claimService;
    private ClaimCategory category;

    @BeforeEach
    void setUp() {
        claimService = new ClaimService(
                claimRepository, claimCategoryRepository, statusHistoryRepository, uploadedDocumentRepository,
                eventPublisher, cacheManager, new SimpleMeterRegistry());
        category = new ClaimCategory("Auto", List.of("CLAIM_FORM", "POLICE_REPORT"));
        // lenient: not every test (e.g. assertViewable_*) actually calls save() - a plain `when`
        // would make Mockito's strict stubbing fail those tests with UnnecessaryStubbingException.
        lenient().when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_savesClaimAndPublishesEvent_whenCategoryExists() {
        UUID categoryId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        CreateClaimRequest request = new CreateClaimRequest("POL-1", categoryId, "Fender bender", new BigDecimal("500.00"));

        when(claimCategoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(claimRepository.findByClaimNumber(anyString())).thenReturn(Optional.empty());

        Claim result = claimService.create(request, customerId);

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.SUBMITTED);
        assertThat(result.getClaimNumber()).startsWith("CLM-");
        verify(statusHistoryRepository).save(any(ClaimStatusHistory.class));
        verify(eventPublisher).publishClaimCreated(result);
    }

    @Test
    void create_throwsResourceNotFound_whenCategoryMissing() {
        UUID categoryId = UUID.randomUUID();
        CreateClaimRequest request = new CreateClaimRequest("POL-1", categoryId, "desc", BigDecimal.TEN);
        when(claimCategoryRepository.findById(categoryId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimService.create(request, UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void decide_throwsInvalidTransition_whenClaimAlreadyTerminal() {
        Claim claim = claimWithStatus(ClaimStatus.APPROVED);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));

        assertThatThrownBy(() -> claimService.decide(claim.getId(), new DecisionRequest("REJECTED", "changed my mind"), UUID.randomUUID()))
                .isInstanceOf(InvalidClaimStatusTransitionException.class);
    }

    @Test
    void decide_transitionsAndPublishesDecisionEvent_whenApproved() {
        Claim claim = claimWithStatus(ClaimStatus.PENDING_ANALYST_REVIEW);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        UUID actorId = UUID.randomUUID();

        Claim result = claimService.decide(claim.getId(), new DecisionRequest("APPROVED", "looks good"), actorId);

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        verify(eventPublisher).publishClaimStatusUpdated(result, ClaimStatus.PENDING_ANALYST_REVIEW, actorId);
        verify(eventPublisher).publishClaimDecision(result, actorId, "looks good");
    }

    @Test
    void decide_doesNotPublishDecisionEvent_whenInfoRequested() {
        Claim claim = claimWithStatus(ClaimStatus.PENDING_ANALYST_REVIEW);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));

        claimService.decide(claim.getId(), new DecisionRequest("INFO_REQUESTED", "need more docs"), UUID.randomUUID());

        verify(eventPublisher, never()).publishClaimDecision(any(), any(), any());
    }

    @Test
    void handleDocumentUploaded_movesToDocumentsPending_onFirstDocumentOnly() {
        Claim claim = claimWithStatus(ClaimStatus.SUBMITTED);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(uploadedDocumentRepository.findByClaimId(claim.getId()))
                .thenReturn(List.of(new ClaimUploadedDocument(claim.getId(), "CLAIM_FORM")));

        claimService.handleDocumentUploaded(claim.getId(), "CLAIM_FORM");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.DOCUMENTS_PENDING);
        verify(eventPublisher, never()).publishClaimValidated(any());
    }

    @Test
    void handleDocumentUploaded_validatesAndTriggersAiReview_whenAllRequiredDocsPresent() {
        Claim claim = claimWithStatus(ClaimStatus.DOCUMENTS_PENDING);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(uploadedDocumentRepository.findByClaimId(claim.getId())).thenReturn(List.of(
                new ClaimUploadedDocument(claim.getId(), "CLAIM_FORM"),
                new ClaimUploadedDocument(claim.getId(), "POLICE_REPORT")
        ));

        claimService.handleDocumentUploaded(claim.getId(), "POLICE_REPORT");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.PENDING_AI_REVIEW);
        verify(eventPublisher).publishClaimValidated(claim);
        verify(eventPublisher).publishAiReviewRequested(claim, "AUTO_VALIDATION");
    }

    @Test
    void assertViewable_allowsOwner() {
        String customerId = UUID.randomUUID().toString();
        claimService.assertViewable(customerId, authenticationFor(customerId, List.of()));
    }

    @Test
    void assertViewable_allowsPrivilegedRole() {
        Authentication auth = authenticationFor(UUID.randomUUID().toString(), List.of("ROLE_CLAIMS_ANALYST"));
        claimService.assertViewable(UUID.randomUUID().toString(), auth);
    }

    @Test
    void assertViewable_throwsAccessDenied_forNonOwnerNonPrivileged() {
        Authentication auth = authenticationFor(UUID.randomUUID().toString(), List.of("ROLE_CUSTOMER"));
        String otherCustomerId = UUID.randomUUID().toString();

        assertThatThrownBy(() -> claimService.assertViewable(otherCustomerId, auth))
                .isInstanceOf(AccessDeniedException.class);
    }

    private Claim claimWithStatus(ClaimStatus status) {
        Claim claim = new Claim("CLM-2026-000001", "POL-1", UUID.randomUUID(), category, "desc", BigDecimal.TEN);
        ReflectionTestUtils.setField(claim, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(claim, "status", status);
        return claim;
    }

    private Authentication authenticationFor(String subject, List<String> authorities) {
        var granted = authorities.stream().map(SimpleGrantedAuthority::new).toList();
        return new UsernamePasswordAuthenticationToken(subject, null, granted);
    }
}
