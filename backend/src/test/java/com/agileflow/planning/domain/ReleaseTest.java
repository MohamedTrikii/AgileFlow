package com.agileflow.planning.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Rules of one release (US-14): name, dates, inside the project's dates, overlap and length. */
class ReleaseTest {

    private static final LocalDate JAN_4 = LocalDate.of(2027, 1, 4);
    private static final LocalDate FEB_26 = LocalDate.of(2027, 2, 26);

    private final Project undated = project(null, null);
    private final Project firstHalf2027 = project(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30));

    private static Project project(LocalDate start, LocalDate end) {
        return new Project(new Team("Core"), new ProjectDetails("AgileFlow", "AGF", null, null, start, end));
    }

    private Release release(String name, LocalDate start, LocalDate end) {
        return new Release(undated.getPlanning(), name, start, end);
    }

    private static void assertRefusedOn(String field, Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessRuleException.class, ex -> assertThat(ex.getField()).isEqualTo(field));
    }

    @Test
    void aValidReleaseKeepsItsTrimmedNameAndDates() {
        Release release = release("  Release 1  ", JAN_4, FEB_26);

        assertThat(release.getName()).isEqualTo("Release 1");
        assertThat(release.getStartDate()).isEqualTo(JAN_4);
        assertThat(release.getEndDate()).isEqualTo(FEB_26);
        assertThat(release.getPlanning()).isSameAs(undated.getPlanning());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "R1", "  R1  "})
    void aNameMissingOrTooShortIsRefused(String name) {
        assertRefusedOn("name", () -> release(name, JAN_4, FEB_26));
    }

    @Test
    void aNameOfEightyCharactersIsTheLongestAccepted() {
        assertThat(release("a".repeat(80), JAN_4, FEB_26).getName()).hasSize(80);
        assertRefusedOn("name", () -> release("a".repeat(81), JAN_4, FEB_26));
    }

    @Test
    void bothDatesAreRequired() {
        assertRefusedOn("startDate", () -> release("Release 1", null, FEB_26));
        assertRefusedOn("endDate", () -> release("Release 1", JAN_4, null));
    }

    @Test
    void theEndMustBeStrictlyAfterTheStart() {
        assertRefusedOn("endDate", () -> release("Release 1", JAN_4, JAN_4));
        assertRefusedOn("endDate", () -> release("Release 1", FEB_26, JAN_4));
        assertThat(release("Release 1", JAN_4, JAN_4.plusDays(1)).lengthInWeeks()).isEqualTo(1);
    }

    @Test
    void datesOutsideTheSupportedYearsAreRefused() {
        assertRefusedOn("startDate", () -> release("Release 1", LocalDate.of(1999, 12, 31), FEB_26));
        assertRefusedOn("endDate", () -> release("Release 1", JAN_4, LocalDate.of(3000, 1, 1)));
        assertRefusedOn("endDate", () -> release("Release 1", JAN_4, LocalDate.MAX));
    }

    @Test
    void aReleaseStaysInsideTheProjectsDates() {
        assertRefusedOn("startDate",
                () -> new Release(firstHalf2027.getPlanning(), "Release 0", LocalDate.of(2026, 12, 20), FEB_26));
        assertRefusedOn("endDate",
                () -> new Release(firstHalf2027.getPlanning(), "Release 9", JAN_4, LocalDate.of(2027, 7, 1)));

        Release wholeProject = new Release(firstHalf2027.getPlanning(), "Whole project",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30));
        assertThat(wholeProject.getStartDate()).isEqualTo(firstHalf2027.getStartDate());
    }

    @Test
    void aProjectWithOnlyAStartDateBoundsOnlyTheStart() {
        Project openEnded = project(LocalDate.of(2027, 1, 1), null);

        assertRefusedOn("startDate",
                () -> new Release(openEnded.getPlanning(), "Release 0", LocalDate.of(2026, 12, 31), FEB_26));
        assertThat(new Release(openEnded.getPlanning(), "Far", JAN_4, LocalDate.of(2030, 1, 1)).getName())
                .isEqualTo("Far");
    }

    @Test
    void releasesSharingADayOverlapButFollowingOnesDoNot() {
        Release first = release("Release 1", JAN_4, FEB_26);

        assertThat(first.overlaps(release("Release 2", FEB_26, LocalDate.of(2027, 4, 1)))).isTrue();
        assertThat(first.overlaps(release("Inside", LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 20)))).isTrue();
        assertThat(first.overlaps(release("Around", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 3, 1)))).isTrue();
        assertThat(first.overlaps(release("Before", LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 4)))).isTrue();
        assertThat(first.overlaps(release("Next", FEB_26.plusDays(1), LocalDate.of(2027, 4, 1)))).isFalse();
        assertThat(first.overlaps(release("Earlier", LocalDate.of(2026, 12, 1), JAN_4.minusDays(1)))).isFalse();
    }

    @Test
    void namesAreComparedIgnoringCase() {
        Release first = release("Release 1", JAN_4, FEB_26);

        assertThat(first.hasSameNameAs(release("  RELEASE 1 ", JAN_4, FEB_26))).isTrue();
        assertThat(first.hasSameNameAs(release("Release 2", JAN_4, FEB_26))).isFalse();
    }

    @Test
    void theLengthIsCountedInWholeWeeksRoundedUp() {
        assertThat(release("Release 1", JAN_4, FEB_26).lengthInWeeks()).isEqualTo(8);
        assertThat(release("One week", JAN_4, JAN_4.plusDays(6)).lengthInWeeks()).isEqualTo(1);
        assertThat(release("A day more", JAN_4, JAN_4.plusDays(7)).lengthInWeeks()).isEqualTo(2);
    }
}
