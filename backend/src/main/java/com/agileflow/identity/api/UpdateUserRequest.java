package com.agileflow.identity.api;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request payload to update an existing user account (US-02). */
public record UpdateUserRequest(
        @NotBlank(message = "Email is required")
                @Email(message = "Enter a valid email")
                @Size(max = AppUser.MAX_EMAIL_LENGTH,
                        message = "Email must be at most " + AppUser.MAX_EMAIL_LENGTH + " characters")
                String email,
        @NotBlank(message = "Full name is required")
                @Size(max = AppUser.MAX_FULL_NAME_LENGTH,
                        message = "Full name must be at most " + AppUser.MAX_FULL_NAME_LENGTH + " characters")
                String fullName,
        @NotNull(message = "System role is required") SystemRole role,
        String password) {}
