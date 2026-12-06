package com.agileflow.team.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.identity.application.UserService;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.team.api.AddTeamMemberRequest;
import com.agileflow.team.api.ChangeMemberRoleRequest;
import com.agileflow.team.api.CreateTeamRequest;
import com.agileflow.team.api.TeamDetailResponse;
import com.agileflow.team.api.TeamMemberResponse;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.infrastructure.TeamRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TeamServiceTest {

    @Mock
    TeamRepository teams;

    @Mock
    UserService userService;

    TeamService service;

    @BeforeEach
    void setUp() {
        service = new TeamService(teams, userService);
    }

    private static AppUser user(long id, String email, String name, SystemRole role) {
        AppUser u = new AppUser(email, "hash", name, role);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void createTeamRejectsDuplicateName() {
        when(teams.existsByNameIgnoreCase("Platform")).thenReturn(true);

        assertThatThrownBy(() -> service.createTeam(new CreateTeamRequest(" Platform ", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void createTeamWithInitialPmPersistsMember() {
        AppUser pm = user(2L, "pm@agileflow.io", "PM", SystemRole.OPERATOR);
        when(teams.existsByNameIgnoreCase("Platform")).thenReturn(false);
        when(userService.requireUser(2L)).thenReturn(pm);
        when(teams.saveAndFlush(any(Team.class))).thenAnswer(inv -> {
            Team t = inv.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 1L);
            return t;
        });

        TeamDetailResponse created = service.createTeam(new CreateTeamRequest("Platform", 2L));

        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.members()).hasSize(1);
        assertThat(created.members().get(0).projectRole()).isEqualTo(ProjectRole.PROJECT_MANAGER);
    }

    @Test
    void nonPmNonAdminCannotAddChangeOrRemoveMembers() {
        Team team = new Team("Platform");
        ReflectionTestUtils.setField(team, "id", 1L);
        AppUser pm = user(10L, "pm@agileflow.io", "PM", SystemRole.OPERATOR);
        AppUser dev = user(11L, "dev@agileflow.io", "Dev", SystemRole.OPERATOR);
        team.addMember(pm, ProjectRole.PROJECT_MANAGER);
        team.addMember(dev, ProjectRole.DEVELOPER);
        when(teams.findWithMembersById(1L)).thenReturn(Optional.of(team));

        AuthenticatedUser devActor = new AuthenticatedUser(11L, false);

        assertThatThrownBy(() -> service.addMember(1L, new AddTeamMemberRequest(12L, ProjectRole.DEVELOPER), devActor))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() ->
                        service.changeMemberRole(1L, 11L, new ChangeMemberRoleRequest(ProjectRole.TEAM_LEAD), devActor))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.removeMember(1L, 11L, devActor))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void teamProjectManagerCanAddAndPromoteMembers() {
        Team team = new Team("Platform");
        ReflectionTestUtils.setField(team, "id", 1L);
        AppUser pm = user(10L, "pm@agileflow.io", "PM", SystemRole.OPERATOR);
        AppUser candidate = user(12L, "po@agileflow.io", "PO", SystemRole.FINANCE);
        team.addMember(pm, ProjectRole.PROJECT_MANAGER);

        when(teams.findWithMembersById(1L)).thenReturn(Optional.of(team));
        when(userService.requireUser(12L)).thenReturn(candidate);
        when(teams.saveAndFlush(team)).thenReturn(team);

        TeamMemberResponse added = service.addMember(
                1L, new AddTeamMemberRequest(12L, ProjectRole.PRODUCT_OWNER), new AuthenticatedUser(10L, false));

        assertThat(added.userId()).isEqualTo(12L);
        assertThat(added.projectRole()).isEqualTo(ProjectRole.PRODUCT_OWNER);
    }
}
