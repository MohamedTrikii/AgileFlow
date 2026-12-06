package com.agileflow.planning.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** The planning of a project: its releases by start date (US-14). */
@Schema(name = "Planning")
public record PlanningResponse(
        @Schema(example = "1") Long projectId,
        @Schema(example = "AGF") String projectKey,
        @Schema(example = "AgileFlow platform") String projectName,
        @Schema(description = "Whether the caller may create releases: the team lead or an administrator")
        boolean canManage,
        List<ReleaseResponse> releases) {}
