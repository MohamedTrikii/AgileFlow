package com.agileflow.board.api;

import com.agileflow.board.application.BoardService;
import com.agileflow.common.error.ApiError;
import com.agileflow.common.security.AuthenticatedUser;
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

/** Endpoints for the Kanban board of a project's active sprint (US-20). */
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
}
