package com.agileflow.identity.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "LoginResponse")
public record LoginResponse(
        @Schema(description = "JWT to send as `Authorization: Bearer <token>`") String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(example = "3600", description = "Lifetime in seconds") long expiresIn,
        UserSummary user) {

    public static final String TOKEN_TYPE = "Bearer";

    @Schema(name = "UserSummary")
    public record UserSummary(
            @Schema(example = "1") Long id,
            @Schema(example = "admin@agileflow.local") String email,
            @Schema(example = "Administrator") String fullName,
            @Schema(example = "[\"ADMIN\"]") List<String> roles) {}
}
