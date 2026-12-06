package com.agileflow.backlog.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** The backlog of a project as a flat list; each item names its parent, so the client builds the tree. */
@Schema(name = "Backlog")
public record BacklogResponse(
        @Schema(example = "1") Long projectId,
        @Schema(example = "AGF") String projectKey,
        @Schema(example = "AgileFlow platform") String projectName,
        @Schema(description = "Whether the caller may create and edit items") boolean canEdit,
        List<WorkItemResponse> items) {}
