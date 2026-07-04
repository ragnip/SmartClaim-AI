package com.smartclaim.claim.service;

import com.smartclaim.claim.config.RedisCacheConfig;
import com.smartclaim.claim.dto.ManagerDashboardSummaryResponse;
import com.smartclaim.claim.entity.Claim;
import com.smartclaim.claim.entity.ClaimStatus;
import com.smartclaim.claim.repository.ClaimRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds the manager dashboard from data claim-service actually owns. Fraud-risk trend is
 * intentionally NOT included here: that data lives in ai-review-service's database, and
 * populating it locally requires the ai.review.completed Kafka consumer from Phase 4/5.
 */
@Service
public class DashboardService {

    private final ClaimRepository claimRepository;
    private final ClaimService claimService;

    public DashboardService(ClaimRepository claimRepository, ClaimService claimService) {
        this.claimRepository = claimRepository;
        this.claimService = claimService;
    }

    /** TTL-only invalidation (smartclaim.cache.dashboard-summary-ttl-seconds) - precise eviction on
     * every claim change would be too chatty for an aggregate that's naturally a bit stale anyway. */
    @Cacheable(cacheNames = RedisCacheConfig.DASHBOARD_SUMMARY_CACHE, key = "'manager'")
    @Transactional(readOnly = true)
    public ManagerDashboardSummaryResponse managerSummary() {
        List<Claim> claims = claimRepository.findAll();

        Map<String, Long> byStatus = Arrays.stream(ClaimStatus.values())
                .collect(Collectors.toMap(Enum::name, status -> claims.stream().filter(c -> c.getStatus() == status).count()));

        Map<String, Long> analystWorkload = claims.stream()
                .filter(c -> c.getAssignedAnalystId() != null && !c.getStatus().isTerminal())
                .collect(Collectors.groupingBy(
                        c -> c.getAssignedAnalystId().toString(),
                        Collectors.counting()
                ));

        return new ManagerDashboardSummaryResponse(
                claims.size(),
                byStatus,
                claimService.avgProcessingTimeHours(),
                analystWorkload
        );
    }
}
