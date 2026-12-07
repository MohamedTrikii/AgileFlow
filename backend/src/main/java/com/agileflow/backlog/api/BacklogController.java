package com.agileflow.backlog.api;

import com.agileflow.backlog.application.BacklogService;
import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for the backlog of a project: epics, features and later stories and tasks (US-07). */
@RestController
@RequestMapping("/api/projects/{projectId}")
@Tag(name = "Backlog", description = "Read a project's backlog, create and edit its work items")
public class BacklogController {

    private final BacklogService service;

    public BacklogController(BacklogService service) {
        this.service = service;
    }

    /** Returns the whole backlog of the project. */
    @GetMapping("/backlog")
    @Operation(summary = "Get the backlog", description = "Every work item of the project; each names its parent.")
    @ApiResponse(responseCode = "200", description = "The backlog")
    @ApiResponse(responseCode = "403", description = "Not a member of the project's team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BacklogResponse backlog(@PathVariable Long projectId, @AuthenticationPrincipal Jwt jwt) {
        return service.backlog(projectId, AuthenticatedUser.from(jwt));
    }

    /** Returns one work item. */
    @GetMapping("/work-items/{id}")
    @Operation(summary = "Get a work item")
    @ApiResponse(responseCode = "200", description = "The work item")
    @ApiResponse(responseCode = "403", description = "Not a member of the project's team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public WorkItemResponse get(@PathVariable Long projectId, @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.get(projectId, id, AuthenticatedUser.from(jwt));
    }

    /** Creates a work item under its parent. */
    @PostMapping("/work-items")
    @Operation(summary = "Create a work item", description = "Epic without parent, feature under an epic, user story under a feature, task under a user story (US-10).")
    @ApiResponse(responseCode = "201", description = "Created in state NEW")
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or an epic, feature or user story by someone other than an administrator or the team's product owner", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "400", description = "Validation failed, wrong parent type (US-10), parent in another project, story points not in 1, 2, 3, 5, 8, 13, remaining hours missing on a task or not 0 to 999.5 in steps of 0.5, or a field of another type", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or parent", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<WorkItemResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateWorkItemRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        WorkItemResponse created = service.create(projectId, request, AuthenticatedUser.from(jwt));
        URI location = URI.create("/api/projects/" + projectId + "/work-items/" + created.id());
        return ResponseEntity.created(location).body(created);
    }

    /** Edits a work item's title, description and priority. */
    @PutMapping("/work-items/{id}")
    @Operation(summary = "Edit a work item", description = "Type and parent cannot change.")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or an epic, feature or user story by someone other than an administrator or the team's product owner", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "400", description = "Validation failed, story points not in 1, 2, 3, 5, 8, 13, remaining hours missing on a task or not 0 to 999.5 in steps of 0.5, or a field of another type", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public WorkItemResponse edit(
            @PathVariable Long projectId,
            @PathVariable Long id,
            @Valid @RequestBody UpdateWorkItemRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.edit(projectId, id, request, AuthenticatedUser.from(jwt));
    }

    /** Gives a story or a task its assignee and backup (US-19). */
    @PutMapping("/work-items/{id}/assignment")
    @Operation(summary = "Assign a story or a task",
            description = "Replaces the assignee and the backup as a pair; both null clear them. Both must be active members of the project's team, the backup needs an assignee and is someone else.")
    @ApiResponse(responseCode = "200", description = "The item with its assignee and backup")
    @ApiResponse(responseCode = "400", description = "Not a story or a task, a user who is not an active member of the team, a backup without an assignee, or the backup is the assignee", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Not an administrator or the team's team lead", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public WorkItemResponse assign(
            @PathVariable Long projectId,
            @PathVariable Long id,
            @RequestBody AssignWorkItemRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.assign(projectId, id, request, AuthenticatedUser.from(jwt));
    }

    /** Moves a work item to another position among its siblings (US-11). */
    @PatchMapping("/work-items/{id}/rank")
    @Operation(summary = "Reorder a work item",
            description = "Moves the item among the items with the same parent; answers that group in its new order, ranked from 0.")
    @ApiResponse(responseCode = "200", description = "The sibling group in its new order")
    @ApiResponse(responseCode = "400", description = "Rank missing, negative, or not below the number of siblings", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Not a member of the team, or an epic, feature or user story by someone other than an administrator or the team's product owner", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<WorkItemResponse> move(
            @PathVariable Long projectId,
            @PathVariable Long id,
            @Valid @RequestBody MoveWorkItemRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return service.move(projectId, id, request.rank(), AuthenticatedUser.from(jwt));
    }

    /** New → Ready (US-13). */
    @PostMapping("/work-items/{id}/ready")
    @Operation(summary = "Mark a user story Ready",
            description = "Needs the Definition of Ready: at most 8 story points and acceptance criteria.")
    @ApiResponse(responseCode = "200", description = "The story, now READY")
    @ApiResponse(responseCode = "403", description = "Not an administrator or the team's product owner", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Not a user story, not NEW, or the Definition of Ready is not met: fieldErrors names each gap", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public WorkItemResponse markReady(
            @PathVariable Long projectId, @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.markReady(projectId, id, AuthenticatedUser.from(jwt));
    }

    /** Ready → New (US-13). */
    @PostMapping("/work-items/{id}/back-to-new")
    @Operation(summary = "Send a Ready story back to New")
    @ApiResponse(responseCode = "200", description = "The story, now NEW")
    @ApiResponse(responseCode = "403", description = "Not an administrator or the team's product owner", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or work item in this project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "The item is not READY", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public WorkItemResponse backToNew(
            @PathVariable Long projectId, @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.backToNew(projectId, id, AuthenticatedUser.from(jwt));
    }
}
