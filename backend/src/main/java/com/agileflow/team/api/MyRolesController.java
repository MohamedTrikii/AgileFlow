package com.agileflow.team.api;

import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.team.application.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** What the signed-in user holds in the teams, for the menu of the frontend (US-06). */
@RestController
@Tag(name = "Me", description = "The signed-in user")
public class MyRolesController {

    private final TeamService teamService;

    public MyRolesController(TeamService teamService) {
        this.teamService = teamService;
    }

    /** Only the caller's own roles: the user id comes from the token, never from the request. */
    @GetMapping("/api/me/project-roles")
    @Operation(summary = "My project roles", description = "The distinct roles the caller holds in any team.")
    @ApiResponse(responseCode = "200", description = "The roles, possibly empty")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public MyProjectRolesResponse myProjectRoles(@AuthenticationPrincipal Jwt jwt) {
        return new MyProjectRolesResponse(teamService.projectRolesOf(AuthenticatedUser.from(jwt).userId()));
    }
}
