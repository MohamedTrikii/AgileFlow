package com.agileflow.project.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ProjectTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_14 = LocalDate.of(2026, 12, 14);

    private static ProjectDetails details(String name, String key, LocalDate start, LocalDate end) {
        return new ProjectDetails(name, key, "  ", null, start, end);
    }

    private static AppUser user(long id, String email) {
        AppUser user = new AppUser(email, "hash", "User " + id, SystemRole.OPERATOR);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void newProjectNormalisesItsFieldsAndComesWithItsPlanning() {
        Project project = new Project(new Team("Core"), details("  AgileFlow  ", " agf ", null, null));

        assertThat(project.getName()).isEqualTo("AgileFlow");
        assertThat(project.getKey()).isEqualTo("AGF");
        assertThat(project.getDescription()).isNull();
        assertThat(project.getStatus()).isEqualTo(ProjectStatus.PLANNED);
        assertThat(project.getPlanning()).isNotNull();
        assertThat(project.getPlanning().getProject()).isSameAs(project);
    }

    @Test
    void acceptsAnEndDateEqualToTheStartDate() {
        Project project = new Project(new Team("Core"), details("AgileFlow", "AGF", DEC_1, DEC_1));

        assertThat(project.getEndDate()).isEqualTo(DEC_1);
    }

    @Test
    void rejectsAnEndDateBeforeTheStartDate() {
        assertThatThrownBy(() -> new Project(new Team("Core"), details("AgileFlow", "AGF", DEC_14, DEC_1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("End date must be on or after the start date")
                .extracting("field").isEqualTo("endDate");
    }

    @Test
    void rejectsANameShorterThanThreeCharactersAfterTrimming() {
        assertThatThrownBy(() -> new Project(new Team("Core"), details("  ab  ", "AGF", null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("name");
    }

    @Test
    void rejectsAKeyStartingWithADigit() {
        assertThatThrownBy(() -> Project.normalizeKey("1AGF"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("key");
    }

    @Test
    void acceptsKeysOfTwoAndTenCharacters() {
        assertThat(Project.normalizeKey("ab")).isEqualTo("AB");
        assertThat(Project.normalizeKey("abcdefghij")).isEqualTo("ABCDEFGHIJ");
    }

    @Test
    void rejectsAKeyOfElevenCharacters() {
        assertThatThrownBy(() -> Project.normalizeKey("abcdefghijk")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateKeepsTheTeamAndAppliesTheSameRules() {
        Team team = new Team("Core");
        Project project = new Project(team, details("AgileFlow", "AGF", null, null));

        project.update(new ProjectDetails("Renamed", "new1", "Goal", ProjectStatus.ACTIVE, DEC_1, DEC_14));

        assertThat(project.getTeam()).isSameAs(team);
        assertThat(project.getKey()).isEqualTo("NEW1");
        assertThat(project.getStatus()).isEqualTo(ProjectStatus.ACTIVE);
        assertThatThrownBy(() -> project.update(details("Renamed", "NEW1", DEC_14, DEC_1)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void isManagedOnlyByTheProjectManagerOfItsTeamAndVisibleToItsMembers() {
        AppUser pm = user(1, "pm@agileflow.io");
        AppUser dev = user(2, "dev@agileflow.io");
        Team team = new Team("Core");
        team.addMember(pm, ProjectRole.PROJECT_MANAGER);
        team.addMember(dev, ProjectRole.DEVELOPER);
        Project project = new Project(team, details("AgileFlow", "AGF", null, null));

        assertThat(project.isManagedBy(1L)).isTrue();
        assertThat(project.isManagedBy(2L)).isFalse();
        assertThat(project.isVisibleTo(2L)).isTrue();
        assertThat(project.isVisibleTo(3L)).isFalse();
    }
}
