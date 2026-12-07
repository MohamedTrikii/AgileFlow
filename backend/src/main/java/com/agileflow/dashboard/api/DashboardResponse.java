package com.agileflow.dashboard.api;

import com.agileflow.backlog.domain.WorkItemState;
import com.agileflow.dashboard.domain.SprintIndicators;
import com.agileflow.planning.api.SprintResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** The dashboard of a project (US-23): its current sprint and the sprint's indicators. */
@Schema(name = "Dashboard")
public record DashboardResponse(
        Long projectId,
        String projectKey,
        String projectName,
        @Schema(description = "The server's day (UTC) the indicators are computed for") LocalDate today,
        @Schema(description = "The active sprint, else the last closed one; null when no sprint has started") SprintResponse sprint,
        SprintIndicators.Progress progress,
        @Schema(description = "One entry per day of the sprint; remaining is null after today") List<SprintIndicators.BurndownDay> burndown,
        @Schema(description = "The sprint's stories and tasks per board column") Map<WorkItemState, Long> byState,
        @Schema(description = "Stories and tasks not Done once the sprint's end date has passed") long lateItems) {}
