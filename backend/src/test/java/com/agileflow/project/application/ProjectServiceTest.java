package com.agileflow.project.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.project.api.ProjectRequest;
import com.agileflow.project.api.ProjectResponse;
import com.agileflow.project.api.ProjectStatsResponse;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.project.domain.ProjectStatus;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.application.TeamService;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    private static final long TEAM_ID = 10L;
    private static final long PROJECT_ID = 1L;
    private static final long PM_ID = 2L;
    private static final long DEV_ID = 3L;
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, true);
    private static final AuthenticatedUser PM = new AuthenticatedUser(PM_ID, false);
    private static final AuthenticatedUser DEV = new AuthenticatedUser(DEV_ID, false);
    private static final AuthenticatedUser OUTSIDER = new AuthenticatedUser(4L, false);

    @Mock
    ProjectRepository projects;

    @Mock
    TeamService teamService;

    ProjectService service;
    Team team;

    @BeforeEach
    void setUp() {
        service = new ProjectService(projects, teamService);
        team = new Team("Core");
        ReflectionTestUtils.setField(team, "id", TEAM_ID);
        team.addMember(user(PM_ID), ProjectRole.PROJECT_MANAGER);
        team.addMember(user(DEV_ID), ProjectRole.DEVELOPER);
    }

    private static AppUser user(long id) {
        AppUser user = new AppUser("user" + id + "@agileflow.io", "hash", "User " + id, SystemRole.OPERATOR);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void theTeamProjectManagerCanCreateAndSeesThatHeCanManage() {
        when(teamService.requireTeam(TEAM_ID)).thenReturn(team);
        when(projects.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.create(request("AGF", TEAM_ID), PM).canManage()).isTrue();
    }

    @Test
    void aMemberWhoIsNotTheProjectManagerCannotCreateEditOrDelete() {
        when(teamService.requireTeam(TEAM_ID)).thenReturn(team);
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(existingProject()));

        assertThatThrownBy(() -> service.create(request("AGF", TEAM_ID), DEV)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.update(PROJECT_ID, request("AGF", TEAM_ID), DEV))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.delete(PROJECT_ID, DEV)).isInstanceOf(ForbiddenException.class);
        verify(projects, never()).saveAndFlush(any());
        verify(projects, never()).delete(any(Project.class));
    }

    @Test
    void aMemberSeesTheProjectButCannotManageIt() {
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(existingProject()));

        assertThat(service.get(PROJECT_ID, DEV).canManage()).isFalse();
    }

    @Test
    void someoneOutsideTheTeamCannotSeeTheProject() {
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(existingProject()));

        assertThatThrownBy(() -> service.get(PROJECT_ID, OUTSIDER)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void aUserInNoTeamGetsAnEmptyListAndZeroStatsWithoutQueryingProjects() {
        when(teamService.teamIdsOf(4L)).thenReturn(List.of());

        assertThat(service.list(null, null, OUTSIDER)).isEmpty();
        assertThat(service.stats(OUTSIDER).total()).isZero();
        verify(projects, never()).countByStatusInTeams(any());
    }

    private static ProjectRequest request(String key, long teamId) {
        return new ProjectRequest("AgileFlow platform", key, null, null, null, null, teamId);
    }

    private Project existingProject() {
        Project project = new Project(team, new ProjectDetails("AgileFlow", "AGF", null, null, null, null));
        ReflectionTestUtils.setField(project, "id", PROJECT_ID);
        return project;
    }

    @Test
    void createSavesTheProjectForItsTeam() {
        when(teamService.requireTeam(TEAM_ID)).thenReturn(team);
        when(projects.existsByKey("AGF")).thenReturn(false);
        when(projects.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponse created = service.create(request(" agf ", TEAM_ID), ADMIN);

        assertThat(created.key()).isEqualTo("AGF");
        assertThat(created.teamId()).isEqualTo(TEAM_ID);
        assertThat(created.teamName()).isEqualTo("Core");
        assertThat(created.status()).isEqualTo(ProjectStatus.PLANNED);
    }

    @Test
    void createRejectsADuplicateKeyWithoutSaving() {
        when(teamService.requireTeam(TEAM_ID)).thenReturn(team);
        when(projects.existsByKey("AGF")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("agf", TEAM_ID), ADMIN))
                .isInstanceOf(ConflictException.class)
                .hasMessage("A project with key AGF already exists");
        verify(projects, never()).saveAndFlush(any());
    }

    @Test
    void createPropagatesAnUnknownTeam() {
        when(teamService.requireTeam(99L)).thenThrow(new NotFoundException("Team 99 not found"));

        assertThatThrownBy(() -> service.create(request("AGF", 99L), ADMIN)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateAllowsKeepingItsOwnKey() {
        Project project = existingProject();
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projects.existsByKeyAndIdNot("AGF", PROJECT_ID)).thenReturn(false);
        when(projects.saveAndFlush(project)).thenReturn(project);

        ProjectResponse updated = service.update(PROJECT_ID, request("AGF", TEAM_ID), ADMIN);

        assertThat(updated.name()).isEqualTo("AgileFlow platform");
    }

    @Test
    void updateRejectsMovingTheProjectToAnotherTeam() {
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(existingProject()));

        assertThatThrownBy(() -> service.update(PROJECT_ID, request("AGF", 77L), ADMIN))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("teamId");
    }

    @Test
    void updateRejectsAKeyUsedByAnotherProject() {
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(existingProject()));
        when(projects.existsByKeyAndIdNot("OTHER", PROJECT_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.update(PROJECT_ID, request("other", TEAM_ID), ADMIN))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void getAnswersNotFoundForAnUnknownProject() {
        when(projects.findWithTeamById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(42L, ADMIN))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Project 42 not found");
    }

    @Test
    void statsListsEveryStatusWithZeroWhenNone() {
        when(projects.countByStatus()).thenReturn(List.of(count(ProjectStatus.ACTIVE, 2)));

        ProjectStatsResponse stats = service.stats(ADMIN);

        assertThat(stats.total()).isEqualTo(2);
        assertThat(stats.byStatus()).hasSize(ProjectStatus.values().length);
        assertThat(stats.byStatus().get(ProjectStatus.ACTIVE)).isEqualTo(2);
        assertThat(stats.byStatus().get(ProjectStatus.PLANNED)).isZero();
    }

    private static ProjectRepository.StatusCount count(ProjectStatus status, long count) {
        return new ProjectRepository.StatusCount() {
            @Override
            public ProjectStatus getStatus() {
                return status;
            }

            @Override
            public long getCount() {
                return count;
            }
        };
    }
}
