package com.agileflow.identity.api;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import java.time.Instant;

/** Public representation of a user account (never includes {@code passwordHash}). */
public record UserResponse(
        Long id,
        String email,
        String fullName,
        SystemRole role,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
