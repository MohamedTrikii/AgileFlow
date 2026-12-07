package com.agileflow.dashboard.api;

import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.dashboard.application.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The dashboard of a project (US-23). */
@RestController
@RequestMapping("/api/projects/{projectId}/dashboard")
@Tag(name = "Dashboard", description = "Sprint progress, burndown and late items")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Get the dashboard", description = "The active sprint, else the last closed one, with its progress, burndown, items by state and late items.")
    @ApiResponse(responseCode = "200", description = "The dashboard")
    @ApiResponse(responseCode = "403", description = "Not a member of the project's team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public DashboardResponse dashboard(@PathVariable Long projectId, @AuthenticationPrincipal Jwt jwt) {
        return service.dashboard(projectId, AuthenticatedUser.from(jwt));
    }
}
