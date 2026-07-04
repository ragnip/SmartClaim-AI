package com.smartclaim.claim.controller;

import com.smartclaim.claim.dto.ManagerDashboardSummaryResponse;
import com.smartclaim.claim.service.DashboardService;
import com.smartclaim.common.web.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/api/dashboard/manager/summary")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ManagerDashboardSummaryResponse> managerSummary() {
        // TODO(Phase 6): wrap with @Cacheable("dashboard-summary") once Redis is wired in
        return ApiResponse.ok(dashboardService.managerSummary());
    }
}
