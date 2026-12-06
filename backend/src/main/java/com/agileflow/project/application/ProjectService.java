package com.agileflow.project.application;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.NotFoundException;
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

/** Project use cases (US-05). Entities never leave this layer: callers get DTOs. */
@Service
public class ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectService.class);
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final ProjectRepository projects;
    private final TeamService teamService;

    public ProjectService(ProjectRepository projects, TeamService teamService) {
        this.projects = projects;
        this.teamService = teamService;
    }

    /** Projects newest first, optionally filtered by status and by a text in the name or key. */
    @Transactional(readOnly = true)
    public List<ProjectResponse> list(ProjectStatus status, String search) {
        Specification<Project> spec = Specification.allOf(
                ProjectRepository.hasStatus(status), ProjectRepository.matches(search));
        return projects.findAll(spec, NEWEST_FIRST).stream().map(ProjectResponse::from).toList();
    }

    /** One project. */
    @Transactional(readOnly = true)
    public ProjectResponse get(Long id) {
        return ProjectResponse.from(findOrThrow(id));
    }

    /** Number of projects in total and per status. */
    @Transactional(readOnly = true)
    public ProjectStatsResponse stats() {
        return toStats(projects.countByStatus());
    }

    /** Creates a project for a team, with its planning. */
    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        Team team = teamService.requireTeam(request.teamId());
        ensureKeyIsFree(Project.normalizeKey(request.key()), null);
        Project saved = projects.saveAndFlush(new Project(team, request.details()));
        log.info("Project created: id={} key={} teamId={}", saved.getId(), saved.getKey(), team.getId());
        return ProjectResponse.from(saved);
    }

    /** Edits a project's details; its team cannot change. */
    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request) {
        Project project = findOrThrow(id);
        ensureSameTeam(project, request.teamId());
        ensureKeyIsFree(Project.normalizeKey(request.key()), id);
        project.update(request.details());
        return ProjectResponse.from(projects.saveAndFlush(project));
    }

    /** Deletes a project and its planning. */
    @Transactional
    public void delete(Long id) {
        Project project = findOrThrow(id);
        projects.delete(project);
        log.info("Project deleted: id={} key={}", id, project.getKey());
    }

    private Project findOrThrow(Long id) {
        return projects.findWithTeamById(id)
                .orElseThrow(() -> new NotFoundException("Project " + id + " not found"));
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
