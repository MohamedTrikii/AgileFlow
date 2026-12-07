package com.agileflow.board.application;

import com.agileflow.backlog.application.BacklogService;
import com.agileflow.backlog.domain.BoardMove;
import com.agileflow.board.api.BoardResponse;
import com.agileflow.board.api.MoveCardRequest;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.planning.api.SprintResponse;
import com.agileflow.planning.application.PlanningService;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Project;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The Kanban board of a project (US-20): the active sprint from the planning, its stories and tasks from the
 * backlog. Every member of the project's team sees it; an item's assignee or backup moves it (US-21).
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
        return board(projectService.requireVisibleProject(projectId, actor), actor);
    }

    /** Moves a card of the active sprint one column (US-21) and answers the board as it now is. */
    @Transactional
    public BoardResponse move(
            Long projectId, Long itemId, BoardMove move, MoveCardRequest request, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        Long activeSprint = planning.activeSprint(project).map(SprintResponse::id).orElse(null);
        backlog.moveOnBoard(projectId, itemId, move, request.from(), activeSprint, actor.userId());
        return board(project, actor);
    }

    /** The product owner accepts a story in review (US-22) and gets the board as it now is. */
    @Transactional
    public BoardResponse accept(Long projectId, Long itemId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        Long activeSprint = planning.activeSprint(project).map(SprintResponse::id).orElse(null);
        backlog.acceptStory(project, itemId, activeSprint, actor);
        return board(project, actor);
    }

    private BoardResponse board(Project project, AuthenticatedUser actor) {
        Optional<SprintResponse> sprint = planning.activeSprint(project);
        return new BoardResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                sprint.orElse(null),
                sprint.map(active -> backlog.sprintItems(project, active.id(), actor))
                        .orElse(List.of()));
    }
}
