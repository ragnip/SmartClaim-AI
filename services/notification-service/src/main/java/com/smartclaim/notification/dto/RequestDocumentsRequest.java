package com.smartclaim.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RequestDocumentsRequest(
        @NotNull UUID claimId,
        @NotNull UUID recipientUserId,
        @NotBlank String message
) {
}
