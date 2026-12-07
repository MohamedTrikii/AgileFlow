package com.agileflow.identity.api;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request payload to create a new user account (US-02). */
public record CreateUserRequest(
        @NotBlank(message = "Email is required")
                @Email(message = "Enter a valid email")
                @Size(max = AppUser.MAX_EMAIL_LENGTH,
                        message = "Email must be at most " + AppUser.MAX_EMAIL_LENGTH + " characters")
                String email,
        @NotBlank(message = "Password is required")
                @Size(min = AppUser.MIN_PASSWORD_LENGTH, max = AppUser.MAX_PASSWORD_LENGTH,
                        message = "Password must be between " + AppUser.MIN_PASSWORD_LENGTH + " and "
                                + AppUser.MAX_PASSWORD_LENGTH + " characters")
                String password,
        @NotBlank(message = "Full name is required")
                @Size(max = AppUser.MAX_FULL_NAME_LENGTH,
                        message = "Full name must be at most " + AppUser.MAX_FULL_NAME_LENGTH + " characters")
                String fullName,
        @NotNull(message = "System role is required") SystemRole role) {}
