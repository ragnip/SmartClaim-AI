package com.smartclaim.claim.service;

import com.smartclaim.claim.config.RedisCacheConfig;
import com.smartclaim.claim.dto.ClaimStatusView;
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
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class ClaimService {

    private static final Set<String> PRIVILEGED_ROLES = Set.of("ROLE_CLAIMS_ANALYST", "ROLE_MANAGER", "ROLE_ADMIN");

    /** Used as changedBy for transitions triggered by a Kafka consumer rather than an authenticated request. */
    public static final UUID SYSTEM_ACTOR_ID = new UUID(0L, 0L);

    private final ClaimRepository claimRepository;
    private final ClaimCategoryRepository claimCategoryRepository;
    private final ClaimStatusHistoryRepository statusHistoryRepository;
    private final ClaimUploadedDocumentRepository uploadedDocumentRepository;
    private final ClaimEventPublisher eventPublisher;
    private final CacheManager cacheManager;
    private final MeterRegistry meterRegistry;

    public ClaimService(ClaimRepository claimRepository,
                         ClaimCategoryRepository claimCategoryRepository,
                         ClaimStatusHistoryRepository statusHistoryRepository,
                         ClaimUploadedDocumentRepository uploadedDocumentRepository,
                         ClaimEventPublisher eventPublisher,
                         CacheManager cacheManager,
                         MeterRegistry meterRegistry) {
        this.claimRepository = claimRepository;
        this.claimCategoryRepository = claimCategoryRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.uploadedDocumentRepository = uploadedDocumentRepository;
        this.eventPublisher = eventPublisher;
        this.cacheManager = cacheManager;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public Claim create(CreateClaimRequest request, UUID customerId) {
        ClaimCategory category = claimCategoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Claim category " + request.categoryId() + " not found"));

        Claim claim = new Claim(
                generateClaimNumber(),
                request.policyNumber(),
                customerId,
                category,
                request.description(),
                request.claimAmount()
        );
        Claim saved = claimRepository.save(claim);
        statusHistoryRepository.save(new ClaimStatusHistory(saved, null, ClaimStatus.SUBMITTED, customerId, "Claim submitted by customer"));
        eventPublisher.publishClaimCreated(saved);
        meterRegistry.counter("smartclaim.claims.created", "category", category.getName()).increment();
        return saved;
    }

    @Transactional(readOnly = true)
    public Claim getById(UUID id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<Claim> getMine(UUID customerId) {
        return claimRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public List<Claim> search(ClaimStatus status, UUID categoryId, UUID assignedAnalystId) {
        Specification<Claim> spec = Specification
                .where(ClaimSpecifications.hasStatus(status))
                .and(ClaimSpecifications.hasCategory(categoryId))
                .and(ClaimSpecifications.assignedTo(assignedAnalystId));
        return claimRepository.findAll(spec);
    }

    @Transactional(readOnly = true)
    public List<ClaimStatusHistory> getStatusHistory(UUID claimId) {
        return statusHistoryRepository.findByClaim_IdOrderByCreatedAtAsc(claimId);
    }

    @Transactional
    public Claim assign(UUID claimId, UUID analystId) {
        Claim claim = getById(claimId);
        claim.setAssignedAnalystId(analystId);
        return claimRepository.save(claim);
    }

    @Transactional
    public Claim decide(UUID claimId, DecisionRequest request, UUID actorId) {
        Claim claim = getById(claimId);
        if (claim.getStatus().isTerminal()) {
            throw new InvalidClaimStatusTransitionException(
                    "Claim " + claim.getClaimNumber() + " is already " + claim.getStatus() + " and cannot be changed further");
        }

        ClaimStatus newStatus = ClaimStatus.valueOf(request.decision());
        Claim saved = transitionStatus(claim, newStatus, actorId, request.reason());
        if (newStatus == ClaimStatus.APPROVED || newStatus == ClaimStatus.REJECTED) {
            eventPublisher.publishClaimDecision(saved, actorId, request.reason());
        }
        return saved;
    }

    @Transactional
    public Claim retriggerAiReview(UUID claimId, UUID actorId) {
        Claim claim = getById(claimId);
        Claim saved = transitionStatus(claim, ClaimStatus.PENDING_AI_REVIEW, actorId, "Analyst manually re-triggered AI review");
        eventPublisher.publishAiReviewRequested(saved, "MANUAL_RETRIGGER");
        return saved;
    }

    /**
     * Consumes document.uploaded (via DocumentUploadedListener): records the upload in the local
     * projection, and when every document type the claim's category requires has been seen,
     * automatically validates the claim and kicks off AI review - no synchronous call to
     * document-service or ai-review-service needed.
     */
    @Transactional
    public void handleDocumentUploaded(UUID claimId, String documentType) {
        Claim claim = getById(claimId);
        uploadedDocumentRepository.save(new ClaimUploadedDocument(claimId, documentType));

        if (claim.getStatus() == ClaimStatus.SUBMITTED) {
            claim = transitionStatus(claim, ClaimStatus.DOCUMENTS_PENDING, SYSTEM_ACTOR_ID, "First document received");
        }

        if (claim.getStatus() != ClaimStatus.DOCUMENTS_PENDING) {
            return;
        }

        Set<String> uploadedTypes = uploadedDocumentRepository.findByClaimId(claimId).stream()
                .map(ClaimUploadedDocument::getDocumentType)
                .collect(Collectors.toSet());

        if (!uploadedTypes.containsAll(claim.getCategory().getRequiredDocuments())) {
            return;
        }

        claim = transitionStatus(claim, ClaimStatus.VALIDATED, SYSTEM_ACTOR_ID, "All required documents received");
        eventPublisher.publishClaimValidated(claim);

        claim = transitionStatus(claim, ClaimStatus.PENDING_AI_REVIEW, SYSTEM_ACTOR_ID, "Auto-triggering AI review");
        eventPublisher.publishAiReviewRequested(claim, "AUTO_VALIDATION");
    }

    /** Consumes ai.review.completed (via AiReviewCompletedListener). */
    @Transactional
    public void handleAiReviewCompleted(UUID claimId) {
        Claim claim = getById(claimId);
        if (claim.getStatus() == ClaimStatus.PENDING_AI_REVIEW) {
            transitionStatus(claim, ClaimStatus.PENDING_ANALYST_REVIEW, SYSTEM_ACTOR_ID, "AI analysis completed");
        }
    }

    /** Backs GET /api/claims/{id}/status - cached so repeated polling never has to hit Postgres. */
    @Cacheable(cacheNames = RedisCacheConfig.CLAIM_STATUS_CACHE, key = "#id")
    @Transactional(readOnly = true)
    public ClaimStatusView getCachedStatus(UUID id) {
        Claim claim = getById(id);
        return new ClaimStatusView(claim.getStatus().name(), claim.getCustomerId().toString());
    }

    @Transactional(readOnly = true)
    public double avgProcessingTimeHours() {
        return claimRepository.findAll().stream()
                .filter(c -> c.getStatus().isTerminal())
                .mapToLong(c -> ChronoUnit.HOURS.between(c.getCreatedAt(), c.getUpdatedAt()))
                .average()
                .orElse(0.0);
    }

    /** Throws if the caller is neither the claim's owner nor a CLAIMS_ANALYST/MANAGER/ADMIN. */
    public void assertViewable(Claim claim, Authentication authentication) {
        assertViewable(claim.getCustomerId().toString(), authentication);
    }

    /** Overload for callers that only have the cached ClaimStatusView, not a full Claim. */
    public void assertViewable(String customerId, Authentication authentication) {
        if (customerId.equals(authentication.getName())) {
            return;
        }
        boolean privileged = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(PRIVILEGED_ROLES::contains);
        if (!privileged) {
            throw new AccessDeniedException("You do not have access to this claim");
        }
    }

    /**
     * Central point for every status change after creation: persists, records history, publishes
     * claim.status.updated, and evicts the claim-status cache entry. Eviction is done directly via
     * CacheManager (not @CacheEvict) because this method is called via self-invocation from within
     * this same class, which bypasses Spring's proxy-based AOP interception entirely.
     */
    private Claim transitionStatus(Claim claim, ClaimStatus newStatus, UUID actorId, String reason) {
        ClaimStatus previous = claim.getStatus();
        claim.setStatus(newStatus);
        Claim saved = claimRepository.save(claim);
        statusHistoryRepository.save(new ClaimStatusHistory(saved, previous, newStatus, actorId, reason));
        eventPublisher.publishClaimStatusUpdated(saved, previous, actorId);
        meterRegistry.counter("smartclaim.claims.status.transitions", "status", newStatus.name()).increment();

        Cache cache = cacheManager.getCache(RedisCacheConfig.CLAIM_STATUS_CACHE);
        if (cache != null) {
            cache.evict(saved.getId());
        }
        return saved;
    }

    private String generateClaimNumber() {
        String candidate;
        do {
            candidate = "CLM-%d-%06d".formatted(Year.now().getValue(), ThreadLocalRandom.current().nextInt(1_000_000));
        } while (claimRepository.findByClaimNumber(candidate).isPresent());
        return candidate;
    }
}
