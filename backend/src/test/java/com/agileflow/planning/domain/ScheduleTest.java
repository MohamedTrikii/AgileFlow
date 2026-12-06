package com.agileflow.planning.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.ConflictException;
import com.agileflow.project.domain.Planning;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Rules between the releases, or the sprints, of one planning (US-14, US-15): unique names, no shared day. */
class ScheduleTest {

    private final Planning planning =
            new Project(new Team("Core"), new ProjectDetails("AgileFlow", "AGF", null, null, null, null)).getPlanning();
    private final Release r1 = release("R1 Foundations", "2027-01-04", "2027-02-26");
    private final Release r2 = release("R2 Planning", "2027-03-01", "2027-04-30");

    private Release release(String name, String start, String end) {
        return new Release(planning, name, LocalDate.parse(start), LocalDate.parse(end));
    }

    private static void assertConflictOn(String field, String messagePart, Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getFieldErrors()).singleElement()
                            .satisfies(error -> assertThat(error.field()).isEqualTo(field));
                    assertThat(ex.getMessage()).contains(messagePart);
                });
    }

    @Test
    void aReleaseInAFreePeriodWithANewNameFits() {
        assertThatCode(() -> Schedule.checkFits(List.of(r1, r2), release("R3 Board", "2027-05-03", "2027-06-25")))
                .doesNotThrowAnyException();
        assertThatCode(() -> Schedule.checkFits(List.of(), r1)).doesNotThrowAnyException();
    }

    @Test
    void aReleaseBetweenTwoOthersFitsWhenItSharesNoDay() {
        assertThatCode(() -> Schedule.checkFits(List.of(r1, r2), release("Gap", "2027-02-27", "2027-02-28")))
                .doesNotThrowAnyException();
    }

    @Test
    void aDuplicateNameIsAConflictOnNameWhateverTheCase() {
        assertConflictOn("name", "R1 Foundations",
                () -> Schedule.checkFits(List.of(r1, r2), release("r1 foundations", "2027-05-03", "2027-06-25")));
    }

    @Test
    void sharingEvenOneDayIsAConflictOnStartDateNamingTheOtherRelease() {
        assertConflictOn("startDate", "R2 Planning",
                () -> Schedule.checkFits(List.of(r1, r2), release("R3 Board", "2027-04-30", "2027-06-25")));
        assertConflictOn("startDate", "R1 Foundations",
                () -> Schedule.checkFits(List.of(r1, r2), release("R0 Early", "2027-01-01", "2027-01-04")));
    }

    @Test
    void theNameIsCheckedBeforeTheDates() {
        assertConflictOn("name", "R1 Foundations",
                () -> Schedule.checkFits(List.of(r1), release("R1 FOUNDATIONS", "2027-01-04", "2027-02-26")));
    }

    private Sprint sprint(Release release, String name, String start, String end) {
        return new Sprint(release, new SprintDetails(name, null, LocalDate.parse(start), LocalDate.parse(end), 30));
    }

    @Test
    void sprintsFollowTheSameRulesAcrossTheReleasesOfTheProject() {
        Sprint s1 = sprint(r1, "Sprint 1", "2027-01-04", "2027-01-15");
        Sprint s2 = sprint(r1, "Sprint 2", "2027-01-18", "2027-01-29");

        assertThatCode(() -> Schedule.checkFits(List.of(s1), s2)).doesNotThrowAnyException();
        assertConflictOn("name", "A sprint named \"Sprint 1\"",
                () -> Schedule.checkFits(List.of(s1, s2), sprint(r2, "SPRINT 1", "2027-03-01", "2027-03-12")));
        assertConflictOn("startDate", "Overlaps the sprint \"Sprint 2\"",
                () -> Schedule.checkFits(List.of(s1, s2), sprint(r1, "Sprint 3", "2027-01-29", "2027-02-05")));
    }
}
