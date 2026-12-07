package com.agileflow.team.application;

import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.identity.application.UserService;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.team.api.AddTeamMemberRequest;
import com.agileflow.team.api.ChangeMemberRoleRequest;
import com.agileflow.team.api.CreateTeamRequest;
import com.agileflow.team.api.MemberCandidateResponse;
import com.agileflow.team.api.TeamDetailResponse;
import com.agileflow.team.api.TeamMemberResponse;
import com.agileflow.team.api.TeamSummaryResponse;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.domain.TeamMember;
import com.agileflow.team.infrastructure.TeamRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Team and membership use cases (US-03, US-04). */
@Service
public class TeamService {

    private static final Logger log = LoggerFactory.getLogger(TeamService.class);

    private final TeamRepository teams;
    private final UserService userService;

    public TeamService(TeamRepository teams, UserService userService) {
        this.teams = teams;
        this.userService = userService;
    }

    /** Teams the actor may see, ordered by name: every team for an administrator, otherwise their own teams. */
    @Transactional(readOnly = true)
    public List<TeamSummaryResponse> listTeams(AuthenticatedUser actor) {
        List<Team> visible = actor.admin()
                ? teams.findAllByOrderByNameAsc()
                : teams.findAllByIdInOrderByNameAsc(teams.findTeamIdsByMemberUserId(actor.userId()));
        return visible.stream().map(TeamSummaryResponse::from).toList();
    }

    /** Returns one team with all its members and leadership status, if the actor may see it. */
    @Transactional(readOnly = true)
    public TeamDetailResponse getTeam(Long teamId, AuthenticatedUser actor) {
        return TeamDetailResponse.from(findVisibleTeam(teamId, actor));
    }

    /** Creates a new team with a unique name and optionally assigns its initial Project Manager. */
    @Transactional
    public TeamDetailResponse createTeam(CreateTeamRequest request) {
        String normalizedName = Team.normalizeName(request.name());
        if (teams.existsByNameIgnoreCase(normalizedName)) {
            throw new ConflictException("name", "A team with this name already exists");
        }
        Team team = new Team(normalizedName);
        if (request.projectManagerId() != null) {
            AppUser projectManager = userService.requireUser(request.projectManagerId());
            team.addMember(projectManager, ProjectRole.PROJECT_MANAGER);
        }
        Team saved = teams.saveAndFlush(team);
        log.info("Team created: id={} name={}", saved.getId(), saved.getName());
        return TeamDetailResponse.from(saved);
    }

    /** Lists all members of a team, if the actor may see it. */
    @Transactional(readOnly = true)
    public List<TeamMemberResponse> listMembers(Long teamId, AuthenticatedUser actor) {
        return findVisibleTeam(teamId, actor).getMembers().stream().map(TeamMemberResponse::from).toList();
    }

    /** Lists active users who are not yet members of this team (for the Add Member dropdown). */
    @Transactional(readOnly = true)
    public List<MemberCandidateResponse> listAvailableUsers(Long teamId, AuthenticatedUser actor) {
        Team team = findTeamOrThrow(teamId);
        ensureCanManageMembers(team, actor);
        Set<Long> existingMemberIds = team.getMembers().stream()
                .map(m -> m.getUser().getId())
                .collect(Collectors.toSet());
        return userService.listActiveUsers().stream()
                .filter(u -> !existingMemberIds.contains(u.getId()))
                .map(MemberCandidateResponse::from)
                .toList();
    }

    /** Adds a user with a project role to a team (only ADMIN or the team's PROJECT_MANAGER). */
    @Transactional
    public TeamMemberResponse addMember(Long teamId, AddTeamMemberRequest request, AuthenticatedUser actor) {
        Team team = findTeamOrThrow(teamId);
        ensureCanManageMembers(team, actor);
        AppUser user = userService.requireUser(request.userId());
        team.addMember(user, request.projectRole());
        Team saved = teams.saveAndFlush(team);
        TeamMember persisted = saved.findMemberByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException("Added member missing after flush"));
        log.info("Member added to team {}: userId={} role={}", teamId, user.getId(), request.projectRole());
        return TeamMemberResponse.from(persisted);
    }

    /** Changes an existing team member's project role (only ADMIN or the team's PROJECT_MANAGER). */
    @Transactional
    public TeamMemberResponse changeMemberRole(
            Long teamId, Long userId, ChangeMemberRoleRequest request, AuthenticatedUser actor) {
        Team team = findTeamOrThrow(teamId);
        ensureCanManageMembers(team, actor);
        team.changeMemberRole(userId, request.projectRole());
        Team saved = teams.saveAndFlush(team);
        TeamMember updated = saved.findMemberByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Updated member missing after flush"));
        log.info("Member role updated in team {}: userId={} role={}", teamId, userId, request.projectRole());
        return TeamMemberResponse.from(updated);
    }

    /** Removes a member from a team (only ADMIN or the team's PROJECT_MANAGER). */
    @Transactional
    public void removeMember(Long teamId, Long userId, AuthenticatedUser actor) {
        Team team = findTeamOrThrow(teamId);
        ensureCanManageMembers(team, actor);
        team.removeMember(userId);
        teams.saveAndFlush(team);
        log.info("Member removed from team {}: userId={}", teamId, userId);
    }

    /** The team, for other features that attach data to a team (projects); 404 when it does not exist. */
    @Transactional(readOnly = true)
    public Team requireTeam(Long teamId) {
        return findTeamOrThrow(teamId);
    }

    /** Ids of the teams the user is a member of, whatever their project role. */
    @Transactional(readOnly = true)
    public List<Long> teamIdsOf(Long userId) {
        return teams.findTeamIdsByMemberUserId(userId);
    }

    /** The distinct roles the user holds in any team, sorted by name; empty when in no team (US-06). */
    @Transactional(readOnly = true)
    public List<ProjectRole> projectRolesOf(Long userId) {
        return teams.findProjectRolesByMemberUserId(userId).stream()
                .sorted(Comparator.comparing(ProjectRole::name))
                .toList();
    }

    private Team findTeamOrThrow(Long teamId) {
        return teams.findWithMembersById(teamId)
                .orElseThrow(() -> new NotFoundException("Team " + teamId + " not found"));
    }

    /** A team is seen by an administrator and by its own members only: its member list holds their emails. */
    private Team findVisibleTeam(Long teamId, AuthenticatedUser actor) {
        Team team = findTeamOrThrow(teamId);
        if (!actor.admin() && !team.isMember(actor.userId())) {
            throw new ForbiddenException("Only an administrator or a member of this team can see it");
        }
        return team;
    }

    private static void ensureCanManageMembers(Team team, AuthenticatedUser actor) {
        if (!actor.admin() && !team.isProjectManager(actor.userId())) {
            throw new ForbiddenException("Only an administrator or this team's project manager can manage members");
        }
    }
}
