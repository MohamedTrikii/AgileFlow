package com.agileflow.planning.application;

import com.agileflow.backlog.api.SprintOutcomeResponse;
import com.agileflow.backlog.application.BacklogService;
import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.planning.api.CreateReleaseRequest;
import com.agileflow.planning.api.CreateSprintRequest;
import com.agileflow.planning.api.PlanningResponse;
import com.agileflow.planning.api.ReleaseResponse;
import com.agileflow.planning.api.SprintCloseResponse;
import com.agileflow.planning.api.SprintPlanResponse;
import com.agileflow.planning.api.SprintResponse;
import com.agileflow.planning.domain.Release;
import com.agileflow.planning.domain.Schedule;
import com.agileflow.planning.domain.Sprint;
import com.agileflow.planning.domain.SprintState;
import com.agileflow.planning.infrastructure.PlanningRepository;
import com.agileflow.planning.infrastructure.ReleaseRepository;
import com.agileflow.planning.infrastructure.SprintRepository;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Planning;
import com.agileflow.project.domain.Project;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Planning use cases (US-14 to US-16): the members of a project's team read its planning; an administrator or the
 * team lead of the project's team creates its releases and their sprints, and plans stories in them.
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
    private final BacklogService backlog;

    public PlanningService(ProjectService projectService, PlanningRepository plannings, ReleaseRepository releases,
            SprintRepository sprints, BacklogService backlog) {
        this.projectService = projectService;
        this.plannings = plannings;
        this.releases = releases;
        this.sprints = sprints;
        this.backlog = backlog;
    }

    /** The project's releases by start date, each with its sprints by start date, and whether the actor plans. */
    @Transactional(readOnly = true)
    public PlanningResponse planning(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        Long planningId = project.getPlanning().getId();
        Map<Long, Integer> loads = backlog.loadBySprint(projectId);
        Map<Long, List<SprintResponse>> sprintsByRelease = sprints.findByPlanningIdOrderByStartDateAscIdAsc(planningId)
                .stream()
                .map(sprint -> SprintResponse.from(sprint, loads.getOrDefault(sprint.getId(), 0)))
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
        return SprintResponse.from(saved, 0);
    }

    /** A sprint of the project with its stories and the Ready stories that may join them (US-16). */
    @Transactional(readOnly = true)
    public SprintPlanResponse sprint(Long projectId, Long sprintId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        return sprintPlan(project, findSprint(project.getPlanning(), sprintId), actor);
    }

    /**
     * Plans a Ready story of the project in a sprint that has not started; its tasks follow it (US-16). Who may do
     * it is checked first, before the sprint and the story are looked up.
     */
    @Transactional
    public SprintPlanResponse planItem(Long projectId, Long sprintId, Long workItemId, AuthenticatedUser actor) {
        Sprint sprint = findSprint(lockPlanningFor(projectId, actor), sprintId);
        sprint.requireOpenForPlanning();
        backlog.planInSprint(projectId, workItemId, sprintId);
        log.info("Story planned: workItemId={} sprintId={} projectId={} by userId={}",
                workItemId, sprintId, projectId, actor.userId());
        return sprintPlan(sprint.getPlanning().getProject(), sprint, actor);
    }

    /** Takes a story out of a sprint that has not started, back to Ready; its tasks follow it (US-16). */
    @Transactional
    public SprintPlanResponse unplanItem(Long projectId, Long sprintId, Long workItemId, AuthenticatedUser actor) {
        Sprint sprint = findSprint(lockPlanningFor(projectId, actor), sprintId);
        sprint.requireOpenForPlanning();
        backlog.unplanFromSprint(projectId, workItemId, sprintId);
        log.info("Story unplanned: workItemId={} sprintId={} projectId={} by userId={}",
                workItemId, sprintId, projectId, actor.userId());
        return sprintPlan(sprint.getPlanning().getProject(), sprint, actor);
    }

    /**
     * Starts a planned sprint (US-17) when no other sprint of the project is active, it holds a story and its load
     * fits its capacity. Who may do it is checked first; the planning stays locked so two starts run one at a time.
     */
    @Transactional
    public SprintPlanResponse startSprint(Long projectId, Long sprintId, AuthenticatedUser actor) {
        Planning planning = lockPlanningFor(projectId, actor);
        Sprint sprint = findSprint(planning, sprintId);
        BacklogService.SprintStories stories = backlog.sprintStories(projectId, sprintId);
        sprint.start(stories.load(), stories.planned().size(),
                sprints.findFirstByPlanningIdAndState(planning.getId(), SprintState.ACTIVE));
        sprints.saveAndFlush(sprint);
        log.info("Sprint started: id={} projectId={} load={} capacity={} by userId={}",
                sprintId, projectId, stories.load(), sprint.getCapacity(), actor.userId());
        return sprintPlan(planning.getProject(), sprint, actor);
    }

    /**
     * Closes the active sprint (US-18): its unfinished stories go back to Ready and their tasks to New, out of the
     * sprint, in the same transaction; Done items stay. Answers the outcome and the closed sprint's plan.
     */
    @Transactional
    public SprintCloseResponse closeSprint(Long projectId, Long sprintId, AuthenticatedUser actor) {
        Planning planning = lockPlanningFor(projectId, actor);
        Sprint sprint = findSprint(planning, sprintId);
        sprint.close();
        sprints.saveAndFlush(sprint);
        SprintOutcomeResponse outcome = backlog.returnUnfinished(projectId, sprintId);
        log.info("Sprint closed: id={} projectId={} donePoints={} returnedPoints={} by userId={}",
                sprintId, projectId, outcome.donePoints(), outcome.returnedPoints(), actor.userId());
        return new SprintCloseResponse(outcome, sprintPlan(planning.getProject(), sprint, actor));
    }

    /**
     * The project's active sprint with its load, if any (US-20). For other features: the caller has checked that
     * the actor sees the project.
     */
    @Transactional(readOnly = true)
    public Optional<SprintResponse> activeSprint(Project project) {
        return sprints.findFirstByPlanningIdAndState(project.getPlanning().getId(), SprintState.ACTIVE)
                .map(sprint -> SprintResponse.from(sprint, backlog.sprintStories(project.getId(), sprint.getId()).load()));
    }

    /**
     * The sprint the dashboard shows (US-23): the active one, else the last closed one by end date, with its load.
     * For other features: the caller has checked that the actor sees the project.
     */
    @Transactional(readOnly = true)
    public Optional<SprintResponse> dashboardSprint(Project project) {
        Long planningId = project.getPlanning().getId();
        return sprints.findFirstByPlanningIdAndState(planningId, SprintState.ACTIVE)
                .or(() -> sprints.findFirstByPlanningIdAndStateOrderByEndDateDescIdDesc(planningId, SprintState.CLOSED))
                .map(sprint -> SprintResponse.from(sprint, backlog.sprintStories(project.getId(), sprint.getId()).load()));
    }

    private SprintPlanResponse sprintPlan(Project project, Sprint sprint, AuthenticatedUser actor) {
        BacklogService.SprintStories stories = backlog.sprintStories(project.getId(), sprint.getId());
        return new SprintPlanResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                canManage(project, actor),
                SprintResponse.from(sprint, stories.load()),
                stories.planned(),
                stories.candidates());
    }

    private Sprint findSprint(Planning planning, Long sprintId) {
        return sprints.findByIdAndPlanningId(sprintId, planning.getId())
                .orElseThrow(() -> new NotFoundException("Sprint " + sprintId + " not found in this project"));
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
