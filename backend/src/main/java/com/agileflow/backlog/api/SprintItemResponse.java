package com.agileflow.backlog.api;

import io.swagger.v3.oas.annotations.media.Schema;

/** A story or a task of a sprint as a card of the board (US-20). */
@Schema(name = "BoardCard")
public record SprintItemResponse(
        WorkItemResponse item,
        @Schema(example = "Plan a sprint", description = "Tasks only: the title of their story") String storyTitle,
        @Schema(description = "Whether the caller may move the card: its assignee or backup (US-21)") boolean canMove,
        @Schema(example = "0", description = "A story's tasks not yet Done; 0 for a task (US-22)") long openTasks,
        @Schema(description = "Whether the caller may accept the story now: product owner or administrator, in review, no open task (US-22)")
        boolean canAccept) {}
