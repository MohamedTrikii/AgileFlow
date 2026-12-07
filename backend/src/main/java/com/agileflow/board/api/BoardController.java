package com.agileflow.board.api;

import com.agileflow.backlog.domain.BoardMove;
import com.agileflow.board.application.BoardService;
import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for the Kanban board of a project's active sprint (US-20) and its moves (US-21). */
@RestController
@RequestMapping("/api/projects/{projectId}/board")
@Tag(name = "Board", description = "The Kanban board of the active sprint")
public class BoardController {

    private final BoardService service;

    public BoardController(BoardService service) {
        this.service = service;
    }

    /** Returns the board of the project's active sprint. */
    @GetMapping
    @Operation(summary = "Get the board", description = "The active sprint and its stories and tasks; sprint is null and there is no card when no sprint is active.")
    @ApiResponse(responseCode = "200", description = "The board")
    @ApiResponse(responseCode = "403", description = "Not a member of the project's team", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BoardResponse board(@PathVariable Long projectId, @AuthenticationPrincipal Jwt jwt) {
        return service.board(projectId, AuthenticatedUser.from(jwt));
    }

    /** Moves the caller's card one column forward (US-21). */
    @PostMapping("/items/{itemId}/forward")
    @Operation(summary = "Move a card forward", description = "To do to In progress to In review; a task on to Done. Only the item's assignee or backup.")
    @ApiResponse(responseCode = "200", description = "The board after the move")
    @ApiResponse(responseCode = "400", description = "from is missing", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Not the item's assignee or backup", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or item", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Not in the active sprint, moved since, or no such move", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BoardResponse forward(@PathVariable Long projectId, @PathVariable Long itemId,
            @Valid @RequestBody MoveCardRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.move(projectId, itemId, BoardMove.FORWARD, request, AuthenticatedUser.from(jwt));
    }

    /** The product owner accepts a story in review (US-22). */
    @PostMapping("/items/{itemId}/accept")
    @Operation(summary = "Accept a story", description = "In review to Done, once all its tasks are Done. Only the product owner or an administrator; a Done item never changes again.")
    @ApiResponse(responseCode = "200", description = "The board after the accept")
    @ApiResponse(responseCode = "403", description = "Not the product owner nor an administrator", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or item", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Not a story in review of the active sprint, or a task still open", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BoardResponse accept(@PathVariable Long projectId, @PathVariable Long itemId, @AuthenticationPrincipal Jwt jwt) {
        return service.accept(projectId, itemId, AuthenticatedUser.from(jwt));
    }

    /** Moves the caller's card one column back (US-21). */
    @PostMapping("/items/{itemId}/back")
    @Operation(summary = "Move a card back", description = "In review to In progress to To do. Only the item's assignee or backup; Done never moves.")
    @ApiResponse(responseCode = "200", description = "The board after the move")
    @ApiResponse(responseCode = "400", description = "from is missing", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Not the item's assignee or backup", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No such project or item", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Not in the active sprint, moved since, or no such move", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BoardResponse back(@PathVariable Long projectId, @PathVariable Long itemId,
            @Valid @RequestBody MoveCardRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.move(projectId, itemId, BoardMove.BACK, request, AuthenticatedUser.from(jwt));
    }
}
