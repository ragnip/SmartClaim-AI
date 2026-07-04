package com.smartclaim.audit.controller;

import com.smartclaim.audit.dto.AuditEventResponse;
import com.smartclaim.audit.service.AuditEventService;
import com.smartclaim.common.web.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@PreAuthorize("hasAnyRole('CLAIMS_ANALYST', 'MANAGER', 'ADMIN')")
public class AuditController {

    private final AuditEventService auditEventService;

    public AuditController(AuditEventService auditEventService) {
        this.auditEventService = auditEventService;
    }

    @GetMapping("/api/audit/claims/{claimId}")
    public ApiResponse<List<AuditEventResponse>> getClaimTrail(@PathVariable UUID claimId) {
        return ApiResponse.ok(auditEventService.getTrailForClaim(claimId).stream().map(AuditEventResponse::from).toList());
    }

    @GetMapping("/api/audit/events")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<AuditEventResponse>> search(@RequestParam(required = false) String entityType,
                                                         @RequestParam(required = false) UUID actorId,
                                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ApiResponse.ok(auditEventService.search(entityType, actorId, from, to).stream()
                .map(AuditEventResponse::from)
                .toList());
    }
}
