package com.agileflow.backlog.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** The backlog of a project as a flat list; each item names its parent, so the client builds the tree. */
@Schema(name = "Backlog")
public record BacklogResponse(
        @Schema(example = "1") Long projectId,
        @Schema(example = "AGF") String projectKey,
        @Schema(example = "AgileFlow platform") String projectName,
        @Schema(description = "Whether the caller may create and edit epics, features and user stories")
        boolean canEdit,
        @Schema(description = "Whether the caller may create and edit tasks: any team member (US-09)")
        boolean canEditTasks,
        List<WorkItemResponse> items) {}
