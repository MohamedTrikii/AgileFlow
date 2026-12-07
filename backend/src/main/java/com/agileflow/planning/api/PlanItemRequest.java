package com.agileflow.planning.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/projects/{projectId}/sprints/{sprintId}/items (US-16). Only this field is read. */
@Schema(name = "PlanItemRequest")
public record PlanItemRequest(
        @Schema(example = "42", description = "A Ready user story of the project; its tasks follow it")
        @NotNull(message = "Choose the story to plan")
        Long workItemId) {}
