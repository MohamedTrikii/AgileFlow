package com.agileflow.identity.api;

import com.agileflow.identity.domain.SystemRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request payload to update an existing user account (US-02). */
public record UpdateUserRequest(
        @NotBlank(message = "Email is required")
                @Email(message = "Enter a valid email")
                @Size(max = 254, message = "Email must be at most 254 characters")
                String email,
        @NotBlank(message = "Full name is required")
                @Size(max = 120, message = "Full name must be at most 120 characters")
                String fullName,
        @NotNull(message = "System role is required") SystemRole role,
        String password) {}
