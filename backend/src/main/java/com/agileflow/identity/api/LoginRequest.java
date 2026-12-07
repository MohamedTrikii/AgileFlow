package com.agileflow.identity.api;

import com.agileflow.identity.domain.AppUser;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "LoginRequest")
public record LoginRequest(
        @Schema(example = "admin@agileflow.local")
        @NotBlank(message = "Email is required")
        @Email(message = "Email is not valid")
        @Size(max = AppUser.MAX_EMAIL_LENGTH,
                message = "Email must be at most " + AppUser.MAX_EMAIL_LENGTH + " characters")
        String email,

        @Schema(example = "change-me", format = "password")
        @NotBlank(message = "Password is required")
        @Size(max = AppUser.MAX_PASSWORD_LENGTH,
                message = "Password must be at most " + AppUser.MAX_PASSWORD_LENGTH + " characters")
        String password) {

    /** Never print the password, even in logs or debugger views. */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
