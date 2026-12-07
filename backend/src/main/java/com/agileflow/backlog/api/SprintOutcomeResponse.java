package com.agileflow.backlog.api;

import io.swagger.v3.oas.annotations.media.Schema;

/** What a closed sprint delivered and what went back to the backlog, counted on its user stories (US-18). */
@Schema(name = "SprintOutcome")
public record SprintOutcomeResponse(
        @Schema(example = "4") int doneStories,
        @Schema(example = "21") int donePoints,
        @Schema(example = "1", description = "Back to Ready in the backlog") int returnedStories,
        @Schema(example = "3") int returnedPoints) {}
