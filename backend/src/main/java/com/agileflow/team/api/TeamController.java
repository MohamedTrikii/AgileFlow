package com.agileflow.team.api;

import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.team.application.TeamService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for teams and team membership / project role management (US-03, US-04). */
@RestController
@RequestMapping("/api/teams")
@Tag(name = "Teams", description = "Team creation and team member role management")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    /** Lists the teams the caller may see, with summary leadership info. */
    @GetMapping
    @Operation(summary = "List teams", description = "Administrators get every team, others only their own, by name.")
    @ApiResponse(responseCode = "200", description = "Teams listed")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<TeamSummaryResponse> listTeams(@AuthenticationPrincipal Jwt jwt) {
        return teamService.listTeams(AuthenticatedUser.from(jwt));
    }

    /** Creates a new team (ADMIN only). */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create team", description = "Creates a new team with a unique name (ADMIN only).")
    @ApiResponse(responseCode = "201", description = "Team created")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "ADMIN role required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Team name already exists", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public TeamDetailResponse createTeam(@Valid @RequestBody CreateTeamRequest request) {
        return teamService.createTeam(request);
    }

    /** Returns team details including members and missing leadership roles. */
    @GetMapping("/{teamId}")
    @Operation(summary = "Get team details", description = "Returns a team, its members, and missing required project roles.")
    @ApiResponse(responseCode = "200", description = "Team found")
    @ApiResponse(responseCode = "403", description = "Not a member of this team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Team not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public TeamDetailResponse getTeam(@PathVariable Long teamId, @AuthenticationPrincipal Jwt jwt) {
        return teamService.getTeam(teamId, AuthenticatedUser.from(jwt));
    }

    /** Lists members of a team. */
    @GetMapping("/{teamId}/members")
    @Operation(summary = "List team members", description = "Returns all members of the team with their project roles.")
    @ApiResponse(responseCode = "200", description = "Members listed")
    @ApiResponse(responseCode = "403", description = "Not a member of this team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Team not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<TeamMemberResponse> listMembers(@PathVariable Long teamId, @AuthenticationPrincipal Jwt jwt) {
        return teamService.listMembers(teamId, AuthenticatedUser.from(jwt));
    }

    /** Lists active users not yet in the team for member assignment. */
    @GetMapping("/{teamId}/available-users")
    @Operation(summary = "List available users", description = "Returns active users not yet in the team (PM or ADMIN).")
    @ApiResponse(responseCode = "200", description = "Available users listed")
    @ApiResponse(responseCode = "403", description = "Only team PM or ADMIN allowed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Team not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<MemberCandidateResponse> listAvailableUsers(
            @PathVariable Long teamId, @AuthenticationPrincipal Jwt jwt) {
        return teamService.listAvailableUsers(teamId, AuthenticatedUser.from(jwt));
    }

    /** Adds a user with a project role to the team. */
    @PostMapping("/{teamId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add team member", description = "Adds a user with a project role (PM or ADMIN; enforces unique PM/PO/Team Lead).")
    @ApiResponse(responseCode = "201", description = "Member added")
    @ApiResponse(responseCode = "400", description = "Validation or inactive user", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Only team PM or ADMIN allowed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Team or user not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "User already in team or role already assigned", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public TeamMemberResponse addMember(
            @PathVariable Long teamId,
            @Valid @RequestBody AddTeamMemberRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return teamService.addMember(teamId, request, AuthenticatedUser.from(jwt));
    }

    /** Changes a team member's project role. */
    @PatchMapping("/{teamId}/members/{userId}/role")
    @Operation(summary = "Change member role", description = "Changes an existing member's project role (PM or ADMIN).")
    @ApiResponse(responseCode = "200", description = "Member role updated")
    @ApiResponse(responseCode = "403", description = "Only team PM or ADMIN allowed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Team or member not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Target singleton role already assigned", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public TeamMemberResponse changeMemberRole(
            @PathVariable Long teamId,
            @PathVariable Long userId,
            @Valid @RequestBody ChangeMemberRoleRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return teamService.changeMemberRole(teamId, userId, request, AuthenticatedUser.from(jwt));
    }

    /** Removes a member from the team. */
    @DeleteMapping("/{teamId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove team member", description = "Removes a user from the team (PM or ADMIN).")
    @ApiResponse(responseCode = "204", description = "Member removed")
    @ApiResponse(responseCode = "403", description = "Only team PM or ADMIN allowed", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Team or member not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public void removeMember(
            @PathVariable Long teamId, @PathVariable Long userId, @AuthenticationPrincipal Jwt jwt) {
        teamService.removeMember(teamId, userId, AuthenticatedUser.from(jwt));
    }
}
