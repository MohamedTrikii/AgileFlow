package com.agileflow.planning.api;

import com.agileflow.backlog.api.WorkItemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** One sprint as its planning screen shows it (US-16): its stories, and the Ready stories that may join them. */
@Schema(name = "SprintPlan")
public record SprintPlanResponse(
        @Schema(example = "1") Long projectId,
        @Schema(example = "AGF") String projectKey,
        @Schema(example = "AgileFlow platform") String projectName,
        @Schema(description = "Whether the caller may plan: the team lead or an administrator") boolean canManage,
        SprintResponse sprint,
        @Schema(description = "The user stories of the sprint, in backlog order") List<WorkItemResponse> stories,
        @Schema(description = "The Ready user stories of the project, in backlog order") List<WorkItemResponse> candidates) {}
