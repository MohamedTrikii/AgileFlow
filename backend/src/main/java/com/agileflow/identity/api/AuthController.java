package com.agileflow.identity.api;

import com.agileflow.common.error.ApiError;
import com.agileflow.identity.application.AuthService;
import com.agileflow.identity.domain.AppUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Sign in and get an access token")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @SecurityRequirements // public: no token needed
    @Operation(summary = "Log in with email and password", description = "Returns a JWT valid for `expiresIn` seconds.")
    @ApiResponse(responseCode = "200", description = "Signed in")
    @ApiResponse(responseCode = "400", description = "Missing or malformed fields", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Invalid email or password", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        AuthService.Authentication auth = authService.login(request.email(), request.password());
        AppUser user = auth.user();
        return new LoginResponse(
                auth.token().value(),
                LoginResponse.TOKEN_TYPE,
                auth.token().lifetime().toSeconds(),
                new LoginResponse.UserSummary(
                        user.getId(), user.getEmail(), user.getFullName(), List.of(user.getRole().name())));
    }
}
