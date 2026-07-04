package com.smartclaim.claim.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from smartclaim.cache.* - see config-repo/claim-service.yml. */
@ConfigurationProperties(prefix = "smartclaim.cache")
public class CacheProperties {

    private long claimStatusTtlSeconds = 60;
    private long dashboardSummaryTtlSeconds = 30;

    public long getClaimStatusTtlSeconds() {
        return claimStatusTtlSeconds;
    }

    public void setClaimStatusTtlSeconds(long claimStatusTtlSeconds) {
        this.claimStatusTtlSeconds = claimStatusTtlSeconds;
    }

    public long getDashboardSummaryTtlSeconds() {
        return dashboardSummaryTtlSeconds;
    }

    public void setDashboardSummaryTtlSeconds(long dashboardSummaryTtlSeconds) {
        this.dashboardSummaryTtlSeconds = dashboardSummaryTtlSeconds;
    }
}
