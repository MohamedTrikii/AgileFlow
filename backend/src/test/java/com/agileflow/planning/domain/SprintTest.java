package com.agileflow.planning.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Rules of one sprint (US-15): name, goal, dates inside its release, at most four weeks, capacity, state. */
class SprintTest {

    private static final LocalDate JAN_4 = LocalDate.of(2027, 1, 4);
    private static final LocalDate JAN_15 = LocalDate.of(2027, 1, 15);

    private final Release r1 = new Release(
            new Project(new Team("Core"), new ProjectDetails("AgileFlow", "AGF", null, null, null, null)).getPlanning(),
            "R1 Foundations", JAN_4, LocalDate.of(2027, 2, 26));

    private Sprint sprint(String name, String goal, LocalDate start, LocalDate end, Integer capacity) {
        return new Sprint(r1, new SprintDetails(name, goal, start, end, capacity));
    }

    private Sprint sprint(LocalDate start, LocalDate end) {
        return sprint("Sprint 1", null, start, end, 30);
    }

    private static void assertRefusedOn(String field, Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessRuleException.class, ex -> assertThat(ex.getField()).isEqualTo(field));
    }

    @Test
    void aNewSprintIsPlannedInItsReleaseAndItsPlanning() {
        Sprint sprint = sprint("  Sprint 1 ", "  Plan releases  ", JAN_4, JAN_15, 30);

        assertThat(sprint.getName()).isEqualTo("Sprint 1");
        assertThat(sprint.getGoal()).isEqualTo("Plan releases");
        assertThat(sprint.getCapacity()).isEqualTo(30);
        assertThat(sprint.getState()).isEqualTo(SprintState.PLANNED);
        assertThat(sprint.getRelease()).isSameAs(r1);
        assertThat(sprint.getPlanning()).isSameAs(r1.getPlanning());
        assertThat(sprint.kind()).isEqualTo("sprint");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "S1"})
    void aNameMissingOrTooShortIsRefused(String name) {
        assertRefusedOn("name", () -> sprint(name, null, JAN_4, JAN_15, 30));
    }

    @Test
    void aNameOfEightyCharactersIsTheLongestAccepted() {
        assertThat(sprint("a".repeat(80), null, JAN_4, JAN_15, 30).getName()).hasSize(80);
        assertRefusedOn("name", () -> sprint("a".repeat(81), null, JAN_4, JAN_15, 30));
    }

    @Test
    void aBlankGoalMeansNoneAndAGoalHasAtMost500Characters() {
        assertThat(sprint("Sprint 1", "   ", JAN_4, JAN_15, 30).getGoal()).isNull();
        assertThat(sprint("Sprint 1", "g".repeat(500), JAN_4, JAN_15, 30).getGoal()).hasSize(500);
        assertRefusedOn("goal", () -> sprint("Sprint 1", "g".repeat(501), JAN_4, JAN_15, 30));
    }

    @Test
    void bothDatesAreRequiredAndTheEndComesAfterTheStart() {
        assertRefusedOn("startDate", () -> sprint(null, JAN_15));
        assertRefusedOn("endDate", () -> sprint(JAN_4, null));
        assertRefusedOn("endDate", () -> sprint(JAN_15, JAN_15));
        assertRefusedOn("endDate", () -> sprint(JAN_15, JAN_4));
    }

    @Test
    void aSprintLastsAtMostFourWeeks() {
        assertThat(sprint(JAN_4, JAN_4.plusDays(27)).getEndDate()).isEqualTo(LocalDate.of(2027, 1, 31));
        assertRefusedOn("endDate", () -> sprint(JAN_4, JAN_4.plusDays(28)));
    }

    @Test
    void aSprintStaysInsideItsRelease() {
        assertRefusedOn("startDate", () -> sprint(LocalDate.of(2027, 1, 3), JAN_15));
        assertRefusedOn("endDate", () -> sprint(LocalDate.of(2027, 2, 15), LocalDate.of(2027, 2, 27)));
        assertThat(sprint(LocalDate.of(2027, 2, 15), LocalDate.of(2027, 2, 26)).getEndDate())
                .isEqualTo(r1.getEndDate());
    }

    @Test
    void theCapacityIsRequiredFrom1To999() {
        assertRefusedOn("capacity", () -> sprint("Sprint 1", null, JAN_4, JAN_15, null));
        assertRefusedOn("capacity", () -> sprint("Sprint 1", null, JAN_4, JAN_15, 0));
        assertRefusedOn("capacity", () -> sprint("Sprint 1", null, JAN_4, JAN_15, -5));
        assertRefusedOn("capacity", () -> sprint("Sprint 1", null, JAN_4, JAN_15, 1000));
        assertThat(sprint("Sprint 1", null, JAN_4, JAN_15, 1).getCapacity()).isEqualTo(1);
        assertThat(sprint("Sprint 1", null, JAN_4, JAN_15, 999).getCapacity()).isEqualTo(999);
    }

    @Test
    void itemsArePlannedOnlyInASprintThatHasNotStarted() {
        Sprint sprint = sprint(JAN_4, JAN_15);
        sprint.requireOpenForPlanning();

        for (SprintState started : new SprintState[] {SprintState.ACTIVE, SprintState.CLOSED}) {
            ReflectionTestUtils.setField(sprint, "state", started);
            assertThatThrownBy(sprint::requireOpenForPlanning)
                    .isInstanceOfSatisfying(ConflictException.class,
                            ex -> assertThat(ex.getFieldErrors().get(0).field()).isEqualTo("state"));
        }
    }

    // --- US-17: start ---

    @Test
    void aPlannedSprintWithinItsCapacityStarts() {
        Sprint sprint = sprint(JAN_4, JAN_15);

        sprint.start(21, 4, Optional.empty());

        assertThat(sprint.getState()).isEqualTo(SprintState.ACTIVE);
        assertThat(sprint.isActive()).isTrue();
    }

    @Test
    void aLoadEqualToTheCapacityStarts() {
        Sprint sprint = sprint(JAN_4, JAN_15);

        sprint.start(30, 6, Optional.empty());

        assertThat(sprint.isActive()).isTrue();
    }

    @Test
    void aLoadOverTheCapacityIsRefusedWithTheGap() {
        Sprint sprint = sprint(JAN_4, JAN_15);

        assertThatThrownBy(() -> sprint.start(36, 6, Optional.empty()))
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getFieldErrors().get(0).field()).isEqualTo("load");
                    assertThat(ex.getMessage()).contains("36 points", "capacity of 30", "take 6 points out");
                });
        assertThat(sprint.getState()).isEqualTo(SprintState.PLANNED);
    }

    @Test
    void anEmptySprintDoesNotStart() {
        assertStartRefusedOn("load", sprint(JAN_4, JAN_15), 0, 0, Optional.empty());
    }

    @Test
    void anotherActiveSprintIsNamedAndComesFirst() {
        Sprint active = sprint("Sprint 0", null, JAN_4, JAN_15, 30);
        active.start(10, 1, Optional.empty());
        Sprint next = sprint("Sprint 1", null, JAN_4, JAN_15, 30);

        assertThatThrownBy(() -> next.start(99, 0, Optional.of(active)))
                .isInstanceOfSatisfying(ConflictException.class, ex -> {
                    assertThat(ex.getFieldErrors().get(0).field()).isEqualTo("state");
                    assertThat(ex.getMessage()).contains("Sprint 0");
                });
    }

    @Test
    void onlyAPlannedSprintStarts() {
        Sprint sprint = sprint(JAN_4, JAN_15);
        sprint.start(10, 1, Optional.empty());

        assertStartRefusedOn("state", sprint, 10, 1, Optional.of(sprint));
        ReflectionTestUtils.setField(sprint, "state", SprintState.CLOSED);
        assertStartRefusedOn("state", sprint, 10, 1, Optional.empty());
    }

    private static void assertStartRefusedOn(
            String field, Sprint sprint, int load, int stories, Optional<Sprint> active) {
        SprintState before = sprint.getState();
        assertThatThrownBy(() -> sprint.start(load, stories, active)).isInstanceOfSatisfying(
                ConflictException.class, ex -> assertThat(ex.getFieldErrors().get(0).field()).isEqualTo(field));
        assertThat(sprint.getState()).isEqualTo(before);
    }

    // --- US-18: close ---

    @Test
    void theActiveSprintClosesForGood() {
        Sprint sprint = sprint(JAN_4, JAN_15);
        sprint.start(10, 1, Optional.empty());

        sprint.close();

        assertThat(sprint.getState()).isEqualTo(SprintState.CLOSED);
        assertThat(sprint.isActive()).isFalse();
        assertThatThrownBy(sprint::close).isInstanceOf(ConflictException.class);
        assertThatThrownBy(sprint::requireOpenForPlanning).isInstanceOf(ConflictException.class);
    }

    @Test
    void aPlannedSprintDoesNotClose() {
        Sprint sprint = sprint(JAN_4, JAN_15);

        assertThatThrownBy(sprint::close).isInstanceOfSatisfying(ConflictException.class,
                ex -> assertThat(ex.getFieldErrors().get(0).field()).isEqualTo("state"));
        assertThat(sprint.getState()).isEqualTo(SprintState.PLANNED);
    }
}
