package com.agileflow.project.api;

import com.agileflow.project.domain.ProjectStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

/** Number of projects in total and per status (every status present, 0 when none). */
@Schema(name = "ProjectStats")
public record ProjectStatsResponse(
        @Schema(example = "4") long total,
        Map<ProjectStatus, Long> byStatus) {}
