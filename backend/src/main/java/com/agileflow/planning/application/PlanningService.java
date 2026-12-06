package com.agileflow.planning.application;

import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.planning.api.CreateReleaseRequest;
import com.agileflow.planning.api.PlanningResponse;
import com.agileflow.planning.api.ReleaseResponse;
import com.agileflow.planning.domain.Release;
import com.agileflow.planning.domain.ReleasePlan;
import com.agileflow.planning.infrastructure.PlanningRepository;
import com.agileflow.planning.infrastructure.ReleaseRepository;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Planning;
import com.agileflow.project.domain.Project;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Planning use cases (US-14): the members of a project's team read its planning; an administrator or the
 * team lead of the project's team creates its releases.
 */
@Service
public class PlanningService {

    private static final Logger log = LoggerFactory.getLogger(PlanningService.class);

    private final ProjectService projectService;
    private final PlanningRepository plannings;
    private final ReleaseRepository releases;

    public PlanningService(ProjectService projectService, PlanningRepository plannings, ReleaseRepository releases) {
        this.projectService = projectService;
        this.plannings = plannings;
        this.releases = releases;
    }

    /** The project's releases by start date, with whether the actor may add one. */
    @Transactional(readOnly = true)
    public PlanningResponse planning(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        return new PlanningResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                canManage(project, actor),
                releases.findByPlanningIdOrderByStartDateAscIdAsc(project.getPlanning().getId()).stream()
                        .map(ReleaseResponse::from)
                        .toList());
    }

    /**
     * Adds a release to the project's planning. Who may do it is checked first; then the release's own rules
     * (400), then how it fits among the others, read under the planning's lock (409).
     */
    @Transactional
    public ReleaseResponse createRelease(Long projectId, CreateReleaseRequest request, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        if (!canManage(project, actor)) {
            throw new ForbiddenException(
                    "Only an administrator or the team lead of this project's team can create its releases");
        }
        Planning planning = plannings.lockById(project.getPlanning().getId())
                .orElseThrow(() -> new IllegalStateException("Project " + projectId + " has no planning"));
        Release release = new Release(planning, request.name(), request.startDate(), request.endDate());
        ReleasePlan.checkFits(releases.findByPlanningIdOrderByStartDateAscIdAsc(planning.getId()), release);
        Release saved = releases.saveAndFlush(release);
        log.info("Release created: id={} projectId={} {}..{} by userId={}",
                saved.getId(), projectId, saved.getStartDate(), saved.getEndDate(), actor.userId());
        return ReleaseResponse.from(saved);
    }

    private static boolean canManage(Project project, AuthenticatedUser actor) {
        return actor.admin() || project.hasTeamLead(actor.userId());
    }
}
