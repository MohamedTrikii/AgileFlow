package com.agileflow.planning.api;

import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.planning.application.PlanningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for the planning of a project: its releases (US-14), their sprints (US-15) and what they hold (US-16). */
@RestController
@RequestMapping("/api/projects/{projectId}")
@Tag(name = "Planning", description = "Read a project's planning, create its releases and sprints")
public class PlanningController {

    private final PlanningService service;

    public PlanningController(PlanningService service) {
        this.service = service;
    }

    /** Returns the planning of the project. */
    @GetMapping("/planning")
    @Operation(summary = "Get the planning", description = "The project's releases by start date.")
    @ApiResponse(responseCode = "200", description = "The planning")
    @ApiResponse(responseCode = "403", description = "Not a member of the project's team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public PlanningResponse planning(@PathVariable Long projectId, @AuthenticationPrincipal Jwt jwt) {
        return service.planning(projectId, AuthenticatedUser.from(jwt));
    }

    /** Creates a release in the project's planning. */
    @PostMapping("/releases")
    @Operation(summary = "Create a release", description = "Inside the project's dates; releases never share a day.")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Validation failed, end not after start, or a date outside the project's dates", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or neither its team lead nor an administrator", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "A release of the project has the same name, or shares a day with this one", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<ReleaseResponse> createRelease(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateReleaseRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        ReleaseResponse created = service.createRelease(projectId, request, AuthenticatedUser.from(jwt));
        URI location = URI.create("/api/projects/" + projectId + "/planning");
        return ResponseEntity.created(location).body(created);
    }

    /** Returns a sprint with its stories and the Ready stories that may join them (US-16). */
    @GetMapping("/sprints/{sprintId}")
    @Operation(summary = "Get a sprint's plan", description = "The sprint with its load, its user stories and the project's Ready stories, each in backlog order.")
    @ApiResponse(responseCode = "200", description = "The sprint's plan")
    @ApiResponse(responseCode = "403", description = "Not a member of the project's team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project, or no such sprint in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public SprintPlanResponse sprint(
            @PathVariable Long projectId, @PathVariable Long sprintId, @AuthenticationPrincipal Jwt jwt) {
        return service.sprint(projectId, sprintId, AuthenticatedUser.from(jwt));
    }

    /** Plans a Ready story in a sprint that has not started; its tasks follow it (US-16). */
    @PostMapping("/sprints/{sprintId}/items")
    @Operation(summary = "Plan a story in a sprint", description = "Ready → To do for the story and New → To do for its tasks. Beyond the capacity is allowed; starting such a sprint is not.")
    @ApiResponse(responseCode = "200", description = "The sprint's plan, with the story")
    @ApiResponse(responseCode = "400", description = "No story given", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or neither its team lead nor an administrator", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project, or no such sprint or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Not a user story, not READY, or the sprint has started", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public SprintPlanResponse planItem(
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @Valid @RequestBody PlanItemRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.planItem(projectId, sprintId, request.workItemId(), AuthenticatedUser.from(jwt));
    }

    /** Takes a story out of a sprint that has not started, back to Ready (US-16). */
    @DeleteMapping("/sprints/{sprintId}/items/{workItemId}")
    @Operation(summary = "Take a story out of a sprint", description = "To do → Ready for the story and To do → New for its tasks.")
    @ApiResponse(responseCode = "200", description = "The sprint's plan, without the story")
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or neither its team lead nor an administrator", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project, or no such sprint or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Not a story planned in this sprint, or the sprint has started", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public SprintPlanResponse unplanItem(
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @PathVariable Long workItemId,
            @AuthenticationPrincipal Jwt jwt) {
        return service.unplanItem(projectId, sprintId, workItemId, AuthenticatedUser.from(jwt));
    }

    /** Starts a planned sprint (US-17). */
    @PostMapping("/sprints/{sprintId}/start")
    @Operation(summary = "Start a sprint", description = "PLANNED → ACTIVE when no other sprint of the project is active, it holds at least one story and its load is at most its capacity.")
    @ApiResponse(responseCode = "200", description = "The sprint's plan, the sprint now ACTIVE")
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or neither its team lead nor an administrator", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project, or no such sprint in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Not PLANNED, another sprint is active (state), or empty or over its capacity (load)", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public SprintPlanResponse startSprint(
            @PathVariable Long projectId, @PathVariable Long sprintId, @AuthenticationPrincipal Jwt jwt) {
        return service.startSprint(projectId, sprintId, AuthenticatedUser.from(jwt));
    }

    /** Closes the active sprint; its unfinished items go back to the backlog (US-18). */
    @PostMapping("/sprints/{sprintId}/close")
    @Operation(summary = "Close a sprint", description = "ACTIVE → CLOSED. Stories not Done go back to READY and their unfinished tasks to NEW, out of the sprint; Done items stay in it.")
    @ApiResponse(responseCode = "200", description = "The outcome (stories and points done and returned) and the closed sprint's plan")
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or neither its team lead nor an administrator", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project, or no such sprint in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "The sprint is not ACTIVE", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public SprintCloseResponse closeSprint(
            @PathVariable Long projectId, @PathVariable Long sprintId, @AuthenticationPrincipal Jwt jwt) {
        return service.closeSprint(projectId, sprintId, AuthenticatedUser.from(jwt));
    }

    /** Creates a planned sprint in a release of the project (US-15). */
    @PostMapping("/releases/{releaseId}/sprints")
    @Operation(summary = "Create a sprint", description = "Inside the release's dates, at most 4 weeks, with a capacity in story points; sprints never share a day. Starts PLANNED.")
    @ApiResponse(responseCode = "201", description = "Created in state PLANNED")
    @ApiResponse(responseCode = "400", description = "Validation failed, end not after start, longer than 28 days, a date outside the release, or a capacity not in 1 to 999", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or neither its team lead nor an administrator", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project, or no such release in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "A sprint of the project has the same name, or shares a day with this one", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<SprintResponse> createSprint(
            @PathVariable Long projectId,
            @PathVariable Long releaseId,
            @Valid @RequestBody CreateSprintRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        SprintResponse created = service.createSprint(projectId, releaseId, request, AuthenticatedUser.from(jwt));
        URI location = URI.create("/api/projects/" + projectId + "/planning");
        return ResponseEntity.created(location).body(created);
    }
}
