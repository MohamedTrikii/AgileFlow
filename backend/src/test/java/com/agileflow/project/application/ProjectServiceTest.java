package com.agileflow.project.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.project.api.ProjectRequest;
import com.agileflow.project.api.ProjectResponse;
import com.agileflow.project.api.ProjectStatsResponse;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.project.domain.ProjectStatus;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.application.TeamService;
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

        ProjectResponse created = service.create(request(" agf ", TEAM_ID));

        assertThat(created.key()).isEqualTo("AGF");
        assertThat(created.teamId()).isEqualTo(TEAM_ID);
        assertThat(created.teamName()).isEqualTo("Core");
        assertThat(created.status()).isEqualTo(ProjectStatus.PLANNED);
    }

    @Test
    void createRejectsADuplicateKeyWithoutSaving() {
        when(teamService.requireTeam(TEAM_ID)).thenReturn(team);
        when(projects.existsByKey("AGF")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("agf", TEAM_ID)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("A project with key AGF already exists");
        verify(projects, never()).saveAndFlush(any());
    }

    @Test
    void createPropagatesAnUnknownTeam() {
        when(teamService.requireTeam(99L)).thenThrow(new NotFoundException("Team 99 not found"));

        assertThatThrownBy(() -> service.create(request("AGF", 99L))).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateAllowsKeepingItsOwnKey() {
        Project project = existingProject();
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projects.existsByKeyAndIdNot("AGF", PROJECT_ID)).thenReturn(false);
        when(projects.saveAndFlush(project)).thenReturn(project);

        ProjectResponse updated = service.update(PROJECT_ID, request("AGF", TEAM_ID));

        assertThat(updated.name()).isEqualTo("AgileFlow platform");
    }

    @Test
    void updateRejectsMovingTheProjectToAnotherTeam() {
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(existingProject()));

        assertThatThrownBy(() -> service.update(PROJECT_ID, request("AGF", 77L)))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("teamId");
    }

    @Test
    void updateRejectsAKeyUsedByAnotherProject() {
        when(projects.findWithTeamById(PROJECT_ID)).thenReturn(Optional.of(existingProject()));
        when(projects.existsByKeyAndIdNot("OTHER", PROJECT_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.update(PROJECT_ID, request("other", TEAM_ID)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void getAnswersNotFoundForAnUnknownProject() {
        when(projects.findWithTeamById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(42L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Project 42 not found");
    }

    @Test
    void statsListsEveryStatusWithZeroWhenNone() {
        when(projects.countByStatus()).thenReturn(List.of(count(ProjectStatus.ACTIVE, 2)));

        ProjectStatsResponse stats = service.stats();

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
