package com.agileflow.board.application;

import com.agileflow.backlog.application.BacklogService;
import com.agileflow.board.api.BoardResponse;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.planning.application.PlanningService;
import com.agileflow.planning.api.SprintResponse;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Project;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The Kanban board of a project (US-20): the active sprint from the planning, its stories and tasks from the
 * backlog. Every member of the project's team sees it.
 */
@Service
public class BoardService {

    private final ProjectService projectService;
    private final PlanningService planning;
    private final BacklogService backlog;

    public BoardService(ProjectService projectService, PlanningService planning, BacklogService backlog) {
        this.projectService = projectService;
        this.planning = planning;
        this.backlog = backlog;
    }

    /** The active sprint and its cards; no sprint and no card when none is active. */
    @Transactional(readOnly = true)
    public BoardResponse board(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        Optional<SprintResponse> sprint = planning.activeSprint(project);
        return new BoardResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                sprint.orElse(null),
                sprint.map(active -> backlog.sprintItems(projectId, active.id(), actor.userId())).orElse(List.of()));
    }
}
