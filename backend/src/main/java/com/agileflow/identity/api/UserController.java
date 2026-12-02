package com.agileflow.identity.api;

import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.identity.application.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administrator endpoints to list, create, update, and activate/deactivate users (US-02). */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Users", description = "User administration (ADMIN only)")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** Lists all user accounts. */
    @GetMapping
    @Operation(summary = "List users", description = "Returns all user accounts (ADMIN only).")
    @ApiResponse(responseCode = "200", description = "Users listed")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "ADMIN role required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<UserResponse> listUsers() {
        return userService.listUsers();
    }

    /** Returns a single user account by id. */
    @GetMapping("/{id}")
    @Operation(summary = "Get user", description = "Returns one user account by id (ADMIN only).")
    @ApiResponse(responseCode = "200", description = "User found")
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse getUser(@PathVariable Long id) {
        return userService.getUser(id);
    }

    /** Creates a new user account. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create user", description = "Creates a new active user with a unique email (ADMIN only).")
    @ApiResponse(responseCode = "201", description = "User created")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Email already used", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    /** Updates an existing user's profile, system role, and optionally password. */
    @PutMapping("/{id}")
    @Operation(summary = "Update user", description = "Updates name, email, system role and optionally password (ADMIN only).")
    @ApiResponse(responseCode = "200", description = "User updated")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Email already used", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(id, request);
    }

    /** Deactivates a user account so they can no longer log in. */
    @PatchMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate user", description = "Prevents a user from logging in while preserving history (ADMIN only).")
    @ApiResponse(responseCode = "200", description = "User deactivated")
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Cannot deactivate own account", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse deactivateUser(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return userService.deactivateUser(id, AuthenticatedUser.from(jwt).userId());
    }

    /** Reactivates a previously deactivated user account. */
    @PatchMapping("/{id}/activate")
    @Operation(summary = "Activate user", description = "Restores login access for a deactivated user (ADMIN only).")
    @ApiResponse(responseCode = "200", description = "User activated")
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse activateUser(@PathVariable Long id) {
        return userService.activateUser(id);
    }
}
