package com.agileflow.board.api;

import com.agileflow.backlog.api.SprintItemResponse;
import com.agileflow.planning.api.SprintResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** The Kanban board of a project's active sprint (US-20). */
@Schema(name = "Board")
public record BoardResponse(
        @Schema(example = "1") Long projectId,
        @Schema(example = "AGF") String projectKey,
        @Schema(example = "AgileFlow platform") String projectName,
        @Schema(description = "The active sprint with its load; null when no sprint is active") SprintResponse sprint,
        @Schema(description = "Its stories and tasks in backlog order, each task right after its story")
        List<SprintItemResponse> cards) {}
