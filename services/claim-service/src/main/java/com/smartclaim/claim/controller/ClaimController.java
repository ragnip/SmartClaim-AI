package com.smartclaim.claim.controller;

import com.smartclaim.claim.dto.AssignClaimRequest;
import com.smartclaim.claim.dto.ClaimDetailResponse;
import com.smartclaim.claim.dto.ClaimResponse;
import com.smartclaim.claim.dto.ClaimStatusHistoryResponse;
import com.smartclaim.claim.dto.CreateClaimRequest;
import com.smartclaim.claim.dto.DecisionRequest;
import com.smartclaim.claim.entity.Claim;
import com.smartclaim.claim.entity.ClaimStatus;
import com.smartclaim.claim.service.ClaimService;
import com.smartclaim.common.web.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping("/api/claims")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ClaimResponse> create(@Valid @RequestBody CreateClaimRequest request, Authentication authentication) {
        UUID customerId = UUID.fromString(authentication.getName());
        return ApiResponse.ok(ClaimResponse.from(claimService.create(request, customerId)));
    }

    @GetMapping("/api/claims")
    @PreAuthorize("hasAnyRole('CLAIMS_ANALYST', 'MANAGER', 'ADMIN')")
    public ApiResponse<List<ClaimResponse>> search(@RequestParam(required = false) ClaimStatus status,
                                                    @RequestParam(required = false) UUID categoryId,
                                                    @RequestParam(required = false) UUID assignedAnalystId) {
        List<ClaimResponse> results = claimService.search(status, categoryId, assignedAnalystId).stream()
                .map(ClaimResponse::from)
                .toList();
        return ApiResponse.ok(results);
    }

    @GetMapping("/api/claims/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<ClaimResponse>> mine(Authentication authentication) {
        UUID customerId = UUID.fromString(authentication.getName());
        return ApiResponse.ok(claimService.getMine(customerId).stream().map(ClaimResponse::from).toList());
    }

    @GetMapping("/api/claims/{id}")
    public ApiResponse<ClaimDetailResponse> getDetail(@PathVariable UUID id, Authentication authentication) {
        Claim claim = claimService.getById(id);
        claimService.assertViewable(claim, authentication);

        List<ClaimStatusHistoryResponse> history = claimService.getStatusHistory(id).stream()
                .map(ClaimStatusHistoryResponse::from)
                .toList();
        return ApiResponse.ok(new ClaimDetailResponse(ClaimResponse.from(claim), history));
    }

    @GetMapping("/api/claims/{id}/status")
    public ApiResponse<String> getStatus(@PathVariable UUID id, Authentication authentication) {
        // TODO(Phase 6): serve this from Redis with a short TTL, invalidated on claim.status.updated
        Claim claim = claimService.getById(id);
        claimService.assertViewable(claim, authentication);
        return ApiResponse.ok(claim.getStatus().name());
    }

    @PatchMapping("/api/claims/{id}/assign")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ClaimResponse> assign(@PathVariable UUID id, @Valid @RequestBody AssignClaimRequest request) {
        return ApiResponse.ok(ClaimResponse.from(claimService.assign(id, request.analystId())));
    }

    @PatchMapping("/api/claims/{id}/decision")
    @PreAuthorize("hasAnyRole('CLAIMS_ANALYST', 'MANAGER')")
    public ApiResponse<ClaimResponse> decide(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request,
                                              Authentication authentication) {
        UUID actorId = UUID.fromString(authentication.getName());
        return ApiResponse.ok(ClaimResponse.from(claimService.decide(id, request, actorId)));
    }

    @PostMapping("/api/claims/{id}/ai-review/retrigger")
    @PreAuthorize("hasAnyRole('CLAIMS_ANALYST', 'MANAGER')")
    public ApiResponse<ClaimResponse> retriggerAiReview(@PathVariable UUID id, Authentication authentication) {
        UUID actorId = UUID.fromString(authentication.getName());
        return ApiResponse.ok(ClaimResponse.from(claimService.retriggerAiReview(id, actorId)));
    }
}
