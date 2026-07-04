package com.smartclaim.user.dto;

import com.smartclaim.user.entity.User;

import java.util.List;

public record UserResponse(
        String id,
        String email,
        String fullName,
        String phone,
        boolean active,
        List<String> roles
) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId().toString(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.isActive(),
                user.getRoles().stream().map(com.smartclaim.user.entity.Role::getName).toList()
        );
    }
}
