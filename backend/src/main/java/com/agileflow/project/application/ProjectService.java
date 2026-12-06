package com.agileflow.project.application;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.project.api.ProjectRequest;
import com.agileflow.project.api.ProjectResponse;
import com.agileflow.project.api.ProjectStatsResponse;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectStatus;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.application.TeamService;
import com.agileflow.team.domain.Team;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Project use cases (US-05). An administrator sees and manages every project; another user sees the
 * projects of their teams and manages those of the teams they are project manager of. Entities never
 * leave this layer: callers get DTOs.
 */
@Service
public class ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectService.class);
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");
    private static final String NOT_A_MANAGER =
            "Only an administrator or this team's project manager can manage its projects";

    private final ProjectRepository projects;
    private final TeamService teamService;

    public ProjectService(ProjectRepository projects, TeamService teamService) {
        this.projects = projects;
        this.teamService = teamService;
    }

    /** Projects the actor may see, newest first, optionally filtered by status and by a text in the name or key. */
    @Transactional(readOnly = true)
    public List<ProjectResponse> list(ProjectStatus status, String search, AuthenticatedUser actor) {
        List<Long> teamIds = actor.admin() ? null : teamService.teamIdsOf(actor.userId());
        if (teamIds != null && teamIds.isEmpty()) {
            return List.of();
        }
        Specification<Project> spec = Specification.allOf(
                ProjectRepository.inTeams(teamIds),
                ProjectRepository.hasStatus(status),
                ProjectRepository.matches(search));
        return projects.findAll(spec, NEWEST_FIRST).stream().map(p -> toResponse(p, actor)).toList();
    }

    /** One project, if the actor may see it. */
    @Transactional(readOnly = true)
    public ProjectResponse get(Long id, AuthenticatedUser actor) {
        Project project = findOrThrow(id);
        ensureCanSee(project, actor);
        return toResponse(project, actor);
    }

    /** Number of projects the actor may see, in total and per status. */
    @Transactional(readOnly = true)
    public ProjectStatsResponse stats(AuthenticatedUser actor) {
        if (actor.admin()) {
            return toStats(projects.countByStatus());
        }
        List<Long> teamIds = teamService.teamIdsOf(actor.userId());
        return toStats(teamIds.isEmpty() ? List.of() : projects.countByStatusInTeams(teamIds));
    }

    /** Creates a project for a team, with its planning (administrator or that team's project manager). */
    @Transactional
    public ProjectResponse create(ProjectRequest request, AuthenticatedUser actor) {
        Team team = teamService.requireTeam(request.teamId());
        if (!actor.admin() && !team.isProjectManager(actor.userId())) {
            throw new ForbiddenException(NOT_A_MANAGER);
        }
        ensureKeyIsFree(Project.normalizeKey(request.key()), null);
        Project saved = projects.saveAndFlush(new Project(team, request.details()));
        log.info("Project created: id={} key={} teamId={} by userId={}",
                saved.getId(), saved.getKey(), team.getId(), actor.userId());
        return toResponse(saved, actor);
    }

    /** Edits a project's details; its team cannot change. */
    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request, AuthenticatedUser actor) {
        Project project = findOrThrow(id);
        ensureCanManage(project, actor);
        ensureSameTeam(project, request.teamId());
        ensureKeyIsFree(Project.normalizeKey(request.key()), id);
        project.update(request.details());
        return toResponse(projects.saveAndFlush(project), actor);
    }

    /** Deletes a project and its planning. */
    @Transactional
    public void delete(Long id, AuthenticatedUser actor) {
        Project project = findOrThrow(id);
        ensureCanManage(project, actor);
        projects.delete(project);
        log.info("Project deleted: id={} key={} by userId={}", id, project.getKey(), actor.userId());
    }

    /**
     * The project, for other features that attach data to it (backlog), after checking the actor may see
     * it: 404 when it does not exist, 403 when the actor is not in its team.
     */
    @Transactional(readOnly = true)
    public Project requireVisibleProject(Long id, AuthenticatedUser actor) {
        Project project = findOrThrow(id);
        ensureCanSee(project, actor);
        return project;
    }

    private Project findOrThrow(Long id) {
        return projects.findWithTeamById(id)
                .orElseThrow(() -> new NotFoundException("Project " + id + " not found"));
    }

    private static boolean canManage(Project project, AuthenticatedUser actor) {
        return actor.admin() || project.isManagedBy(actor.userId());
    }

    private static void ensureCanManage(Project project, AuthenticatedUser actor) {
        if (!canManage(project, actor)) {
            throw new ForbiddenException(NOT_A_MANAGER);
        }
    }

    private static void ensureCanSee(Project project, AuthenticatedUser actor) {
        if (!actor.admin() && !project.isVisibleTo(actor.userId())) {
            throw new ForbiddenException("Only the members of this project's team can see it");
        }
    }

    private void ensureKeyIsFree(String key, Long ownId) {
        boolean taken = ownId == null ? projects.existsByKey(key) : projects.existsByKeyAndIdNot(key, ownId);
        if (taken) {
            throw new ConflictException("key", "A project with key " + key + " already exists");
        }
    }

    private static void ensureSameTeam(Project project, Long teamId) {
        if (!Objects.equals(project.getTeam().getId(), teamId)) {
            throw new BusinessRuleException("teamId", "A project cannot be moved to another team");
        }
    }

    private static ProjectResponse toResponse(Project project, AuthenticatedUser actor) {
        return ProjectResponse.from(project, canManage(project, actor));
    }

    private static ProjectStatsResponse toStats(List<ProjectRepository.StatusCount> rows) {
        Map<ProjectStatus, Long> byStatus = new EnumMap<>(ProjectStatus.class);
        for (ProjectStatus status : ProjectStatus.values()) {
            byStatus.put(status, 0L);
        }
        long total = 0;
        for (ProjectRepository.StatusCount row : rows) {
            byStatus.put(row.getStatus(), row.getCount());
            total += row.getCount();
        }
        return new ProjectStatsResponse(total, byStatus);
    }
}
