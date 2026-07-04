package com.smartclaim.aireview.controller;

import com.smartclaim.aireview.dto.ReviewRuleRequest;
import com.smartclaim.aireview.dto.ReviewRuleResponse;
import com.smartclaim.aireview.service.ReviewRuleService;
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
@PreAuthorize("hasRole('ADMIN')")
public class ReviewRuleController {

    private final ReviewRuleService reviewRuleService;

    public ReviewRuleController(ReviewRuleService reviewRuleService) {
        this.reviewRuleService = reviewRuleService;
    }

    @GetMapping("/api/review-rules")
    public ApiResponse<List<ReviewRuleResponse>> list() {
        return ApiResponse.ok(reviewRuleService.listAll().stream().map(ReviewRuleResponse::from).toList());
    }

    @PostMapping("/api/review-rules")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReviewRuleResponse> create(@Valid @RequestBody ReviewRuleRequest request) {
        return ApiResponse.ok(ReviewRuleResponse.from(reviewRuleService.create(request)));
    }

    @PutMapping("/api/review-rules/{id}")
    public ApiResponse<ReviewRuleResponse> update(@PathVariable UUID id, @Valid @RequestBody ReviewRuleRequest request) {
        return ApiResponse.ok(ReviewRuleResponse.from(reviewRuleService.update(id, request)));
    }
}
