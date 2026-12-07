package com.agileflow.backlog.api;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Body of PUT /api/projects/{projectId}/work-items/{id}/assignment (US-19): the whole pair, replacing the previous
 * one; both null clear it. Only these fields are read.
 */
@Schema(name = "AssignWorkItemRequest")
public record AssignWorkItemRequest(
        @Schema(example = "7", description = "An active member of the project's team; null for nobody")
        Long assigneeId,
        @Schema(example = "8", description = "Another active member of the team; needs an assignee")
        Long backupId) {}
