package com.agileflow.identity.api;

import com.agileflow.identity.domain.SystemRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request payload to create a new user account (US-02). */
public record CreateUserRequest(
        @NotBlank(message = "Email is required")
                @Email(message = "Enter a valid email")
                @Size(max = 254, message = "Email must be at most 254 characters")
                String email,
        @NotBlank(message = "Password is required")
                @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
                String password,
        @NotBlank(message = "Full name is required")
                @Size(max = 120, message = "Full name must be at most 120 characters")
                String fullName,
        @NotNull(message = "System role is required") SystemRole role) {}
