package com.smartclaim.notification.controller;

import com.smartclaim.common.web.ApiResponse;
import com.smartclaim.notification.dto.NotificationResponse;
import com.smartclaim.notification.dto.RequestDocumentsRequest;
import com.smartclaim.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/api/notifications/mine")
    public ApiResponse<List<NotificationResponse>> mine(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ApiResponse.ok(notificationService.listMine(userId).stream().map(NotificationResponse::from).toList());
    }

    @PostMapping("/api/notifications/request-documents")
    @PreAuthorize("hasAnyRole('CLAIMS_ANALYST', 'MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<NotificationResponse> requestDocuments(@Valid @RequestBody RequestDocumentsRequest request) {
        return ApiResponse.ok(NotificationResponse.from(notificationService.requestDocuments(request)));
    }
}
