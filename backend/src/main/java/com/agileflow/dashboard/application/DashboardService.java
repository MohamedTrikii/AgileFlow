package com.agileflow.dashboard.application;

import com.agileflow.backlog.api.WorkItemResponse;
import com.agileflow.backlog.application.BacklogService;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.dashboard.api.DashboardResponse;
import com.agileflow.dashboard.domain.SprintIndicators;
import com.agileflow.dashboard.domain.WorkFact;
import com.agileflow.planning.api.SprintResponse;
import com.agileflow.planning.application.PlanningService;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Project;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The dashboard of a project (US-23): the current sprint from the planning, its items from the backlog, and the
 * indicators computed from them for today (UTC). Every member of the project's team sees it.
 */
@Service
public class DashboardService {

    private final ProjectService projectService;
    private final PlanningService planning;
    private final BacklogService backlog;
    private final Clock clock;

    public DashboardService(ProjectService projectService, PlanningService planning, BacklogService backlog, Clock clock) {
        this.projectService = projectService;
        this.planning = planning;
        this.backlog = backlog;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        Optional<SprintResponse> sprint = planning.dashboardSprint(project);
        SprintIndicators indicators = sprint
                .map(shown -> SprintIndicators.of(shown.startDate(), shown.endDate(),
                        facts(backlog.sprintWork(projectId, shown.id())), today))
                .orElseGet(SprintIndicators::none);
        return new DashboardResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                today,
                sprint.orElse(null),
                indicators.progress(),
                indicators.burndown(),
                indicators.byState(),
                indicators.lateItems());
    }

    private static List<WorkFact> facts(List<WorkItemResponse> items) {
        return items.stream()
                .map(item -> new WorkFact(
                        item.type(),
                        item.state(),
                        item.storyPoints() == null ? 0 : item.storyPoints(),
                        item.doneAt() == null ? null : item.doneAt().atZone(ZoneOffset.UTC).toLocalDate()))
                .toList();
    }
}
