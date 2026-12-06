package com.agileflow.planning.application;

import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.planning.api.CreateReleaseRequest;
import com.agileflow.planning.api.CreateSprintRequest;
import com.agileflow.planning.api.PlanningResponse;
import com.agileflow.planning.api.ReleaseResponse;
import com.agileflow.planning.api.SprintResponse;
import com.agileflow.planning.domain.Release;
import com.agileflow.planning.domain.Schedule;
import com.agileflow.planning.domain.Sprint;
import com.agileflow.planning.infrastructure.PlanningRepository;
import com.agileflow.planning.infrastructure.ReleaseRepository;
import com.agileflow.planning.infrastructure.SprintRepository;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Planning;
import com.agileflow.project.domain.Project;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Planning use cases (US-14, US-15): the members of a project's team read its planning; an administrator or the
 * team lead of the project's team creates its releases and their sprints.
 */
@Service
public class PlanningService {

    private static final Logger log = LoggerFactory.getLogger(PlanningService.class);
    private static final String NOT_THE_TEAM_LEAD =
            "Only an administrator or the team lead of this project's team can plan its releases and sprints";

    private final ProjectService projectService;
    private final PlanningRepository plannings;
    private final ReleaseRepository releases;
    private final SprintRepository sprints;

    public PlanningService(ProjectService projectService, PlanningRepository plannings, ReleaseRepository releases,
            SprintRepository sprints) {
        this.projectService = projectService;
        this.plannings = plannings;
        this.releases = releases;
        this.sprints = sprints;
    }

    /** The project's releases by start date, each with its sprints by start date, and whether the actor plans. */
    @Transactional(readOnly = true)
    public PlanningResponse planning(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        Long planningId = project.getPlanning().getId();
        Map<Long, List<SprintResponse>> sprintsByRelease = sprints.findByPlanningIdOrderByStartDateAscIdAsc(planningId)
                .stream()
                .map(SprintResponse::from)
                .collect(Collectors.groupingBy(SprintResponse::releaseId));
        return new PlanningResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                canManage(project, actor),
                releases.findByPlanningIdOrderByStartDateAscIdAsc(planningId).stream()
                        .map(release -> ReleaseResponse.from(
                                release, sprintsByRelease.getOrDefault(release.getId(), List.of())))
                        .toList());
    }

    /**
     * Adds a release to the project's planning. Who may do it is checked first; then the release's own rules
     * (400), then how it fits among the others, read under the planning's lock (409).
     */
    @Transactional
    public ReleaseResponse createRelease(Long projectId, CreateReleaseRequest request, AuthenticatedUser actor) {
        Planning planning = lockPlanningFor(projectId, actor);
        Release release = new Release(planning, request.name(), request.startDate(), request.endDate());
        Schedule.checkFits(releases.findByPlanningIdOrderByStartDateAscIdAsc(planning.getId()), release);
        Release saved = releases.saveAndFlush(release);
        log.info("Release created: id={} projectId={} {}..{} by userId={}",
                saved.getId(), projectId, saved.getStartDate(), saved.getEndDate(), actor.userId());
        return ReleaseResponse.from(saved);
    }

    /**
     * Adds a planned sprint to a release of the project. Who may do it is checked first, before the release is
     * looked up (404 when not in this project); then the sprint's own rules (400), then how it fits among the
     * project's other sprints, read under the planning's lock (409).
     */
    @Transactional
    public SprintResponse createSprint(
            Long projectId, Long releaseId, CreateSprintRequest request, AuthenticatedUser actor) {
        Planning planning = lockPlanningFor(projectId, actor);
        Release release = releases.findByIdAndPlanningId(releaseId, planning.getId())
                .orElseThrow(() -> new NotFoundException("Release " + releaseId + " not found in this project"));
        Sprint sprint = new Sprint(release, request.details());
        Schedule.checkFits(sprints.findByPlanningIdOrderByStartDateAscIdAsc(planning.getId()), sprint);
        Sprint saved = sprints.saveAndFlush(sprint);
        log.info("Sprint created: id={} releaseId={} projectId={} {}..{} capacity={} by userId={}",
                saved.getId(), releaseId, projectId, saved.getStartDate(), saved.getEndDate(), saved.getCapacity(),
                actor.userId());
        return SprintResponse.from(saved);
    }

    /**
     * The planning of a project the actor plans, locked until the end of the transaction so that what is added
     * is compared with everything already there.
     */
    private Planning lockPlanningFor(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        if (!canManage(project, actor)) {
            throw new ForbiddenException(NOT_THE_TEAM_LEAD);
        }
        return plannings.lockById(project.getPlanning().getId())
                .orElseThrow(() -> new IllegalStateException("Project " + projectId + " has no planning"));
    }

    private static boolean canManage(Project project, AuthenticatedUser actor) {
        return actor.admin() || project.hasTeamLead(actor.userId());
    }
}
