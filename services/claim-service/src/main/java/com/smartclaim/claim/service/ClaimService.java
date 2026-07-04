package com.smartclaim.claim.service;

import com.smartclaim.claim.dto.CreateClaimRequest;
import com.smartclaim.claim.dto.DecisionRequest;
import com.smartclaim.claim.entity.Claim;
import com.smartclaim.claim.entity.ClaimCategory;
import com.smartclaim.claim.entity.ClaimStatus;
import com.smartclaim.claim.entity.ClaimStatusHistory;
import com.smartclaim.claim.exception.InvalidClaimStatusTransitionException;
import com.smartclaim.claim.repository.ClaimCategoryRepository;
import com.smartclaim.claim.repository.ClaimRepository;
import com.smartclaim.claim.repository.ClaimStatusHistoryRepository;
import com.smartclaim.common.web.ResourceNotFoundException;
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

@Service
public class ClaimService {

    private static final Set<String> PRIVILEGED_ROLES = Set.of("ROLE_CLAIMS_ANALYST", "ROLE_MANAGER", "ROLE_ADMIN");

    private final ClaimRepository claimRepository;
    private final ClaimCategoryRepository claimCategoryRepository;
    private final ClaimStatusHistoryRepository statusHistoryRepository;

    public ClaimService(ClaimRepository claimRepository,
                         ClaimCategoryRepository claimCategoryRepository,
                         ClaimStatusHistoryRepository statusHistoryRepository) {
        this.claimRepository = claimRepository;
        this.claimCategoryRepository = claimCategoryRepository;
        this.statusHistoryRepository = statusHistoryRepository;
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
        recordStatusChange(saved, null, ClaimStatus.SUBMITTED, customerId, "Claim submitted by customer");

        // TODO(Phase 4): publish claim.created to Kafka here (see docs/kafka-events.md)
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

        ClaimStatus previousStatus = claim.getStatus();
        ClaimStatus newStatus = ClaimStatus.valueOf(request.decision());
        claim.setStatus(newStatus);
        Claim saved = claimRepository.save(claim);
        recordStatusChange(saved, previousStatus, newStatus, actorId, request.reason());

        // TODO(Phase 4): publish claim.approved/claim.rejected + claim.status.updated to Kafka here
        return saved;
    }

    @Transactional
    public Claim retriggerAiReview(UUID claimId, UUID actorId) {
        Claim claim = getById(claimId);
        ClaimStatus previousStatus = claim.getStatus();
        claim.setStatus(ClaimStatus.PENDING_AI_REVIEW);
        Claim saved = claimRepository.save(claim);
        recordStatusChange(saved, previousStatus, ClaimStatus.PENDING_AI_REVIEW, actorId,
                "Analyst manually re-triggered AI review");

        // TODO(Phase 4): publish ai.review.requested (triggerReason=MANUAL_RETRIGGER) to Kafka here
        return saved;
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
        if (claim.getCustomerId().toString().equals(authentication.getName())) {
            return;
        }
        boolean privileged = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(PRIVILEGED_ROLES::contains);
        if (!privileged) {
            throw new AccessDeniedException("You do not have access to this claim");
        }
    }

    private void recordStatusChange(Claim claim, ClaimStatus previous, ClaimStatus next, UUID actorId, String reason) {
        statusHistoryRepository.save(new ClaimStatusHistory(claim, previous, next, actorId, reason));
    }

    private String generateClaimNumber() {
        String candidate;
        do {
            candidate = "CLM-%d-%06d".formatted(Year.now().getValue(), ThreadLocalRandom.current().nextInt(1_000_000));
        } while (claimRepository.findByClaimNumber(candidate).isPresent());
        return candidate;
    }
}
