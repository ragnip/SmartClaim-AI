package com.smartclaim.claim.controller;

import com.smartclaim.claim.dto.ClaimCategoryRequest;
import com.smartclaim.claim.dto.ClaimCategoryResponse;
import com.smartclaim.claim.service.ClaimCategoryService;
import com.smartclaim.common.web.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ClaimCategoryController {

    private final ClaimCategoryService claimCategoryService;

    public ClaimCategoryController(ClaimCategoryService claimCategoryService) {
        this.claimCategoryService = claimCategoryService;
    }

    /** Open to any authenticated user - a CUSTOMER submitting a claim needs this list to pick a category. */
    @GetMapping("/api/claim-categories")
    public ApiResponse<List<ClaimCategoryResponse>> list() {
        return ApiResponse.ok(claimCategoryService.listAll().stream().map(ClaimCategoryResponse::from).toList());
    }

    @PostMapping("/api/claim-categories")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ClaimCategoryResponse> create(@Valid @RequestBody ClaimCategoryRequest request) {
        return ApiResponse.ok(ClaimCategoryResponse.from(claimCategoryService.create(request)));
    }

    @PutMapping("/api/claim-categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ClaimCategoryResponse> update(@PathVariable UUID id, @Valid @RequestBody ClaimCategoryRequest request) {
        return ApiResponse.ok(ClaimCategoryResponse.from(claimCategoryService.update(id, request)));
    }
}
