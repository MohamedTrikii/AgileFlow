package com.agileflow.backlog.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Body of PATCH /api/projects/{projectId}/work-items/{id}/rank: the new position among the siblings. */
@Schema(name = "MoveWorkItemRequest")
public record MoveWorkItemRequest(
        @Schema(example = "0", description = "From 0 (first) to the number of siblings minus 1 (last)")
        @NotNull(message = "Rank is required")
        Integer rank) {}
