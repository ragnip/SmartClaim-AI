package com.smartclaim.user.dto;

import java.util.List;

public record AuthResponse(
        String token,
        String userId,
        String email,
        List<String> roles
) {
}
