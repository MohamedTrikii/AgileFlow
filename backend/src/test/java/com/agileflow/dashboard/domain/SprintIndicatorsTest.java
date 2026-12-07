package com.agileflow.dashboard.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.backlog.domain.WorkItemState;
import com.agileflow.backlog.domain.WorkItemType;
import com.agileflow.dashboard.domain.SprintIndicators.BurndownDay;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The indicators of a sprint (US-23), on the spec's 10-day sprint of 5, 3 and 2 points. */
class SprintIndicatorsTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 4);
    private static final LocalDate END = START.plusDays(9);

    private static WorkFact story(int points, WorkItemState state, LocalDate doneOn) {
        return new WorkFact(WorkItemType.USER_STORY, state, points, doneOn);
    }

    private static WorkFact task(WorkItemState state) {
        return new WorkFact(WorkItemType.TASK, state, 0, null);
    }

    private static final List<WorkFact> ITEMS = List.of(
            story(5, WorkItemState.IN_PROGRESS, null),
            task(WorkItemState.IN_REVIEW),
            story(3, WorkItemState.DONE, START.plusDays(1)),
            task(WorkItemState.DONE),
            story(2, WorkItemState.TO_DO, null));

    private static List<Integer> remaining(SprintIndicators indicators) {
        return indicators.burndown().stream().map(BurndownDay::remaining).toList();
    }

    @Test
    void progressCountsTheStoriesPoints() {
        SprintIndicators indicators = SprintIndicators.of(START, END, ITEMS, START.plusDays(3));

        assertThat(indicators.progress()).isEqualTo(new SprintIndicators.Progress(3, 10, 1, 3));
    }

    @Test
    void theBurndownFallsOnTheDayAStoryIsDoneAndStopsToday() {
        SprintIndicators indicators = SprintIndicators.of(START, END, ITEMS, START.plusDays(3));

        assertThat(indicators.burndown()).hasSize(10);
        assertThat(indicators.burndown().get(0).date()).isEqualTo(START);
        assertThat(indicators.burndown().get(9).date()).isEqualTo(END);
        assertThat(remaining(indicators)).containsExactly(10, 7, 7, 7, null, null, null, null, null, null);
    }

    @Test
    void theIdealLineGoesStraightFromTheTotalToZero() {
        List<Double> ideal = SprintIndicators.of(START, END, ITEMS, START).burndown().stream()
                .map(BurndownDay::ideal).toList();

        assertThat(ideal.get(0)).isEqualTo(10.0);
        assertThat(ideal.get(1)).isEqualTo(8.9);
        assertThat(ideal.get(9)).isEqualTo(0.0);
    }

    @Test
    void itemsAreCountedPerBoardColumnInOrder() {
        SprintIndicators indicators = SprintIndicators.of(START, END, ITEMS, START);

        assertThat(indicators.byState()).containsExactly(
                java.util.Map.entry(WorkItemState.TO_DO, 1L),
                java.util.Map.entry(WorkItemState.IN_PROGRESS, 1L),
                java.util.Map.entry(WorkItemState.IN_REVIEW, 1L),
                java.util.Map.entry(WorkItemState.DONE, 2L));
    }

    @Test
    void itemsNotDoneAreLateOnlyOnceTheEndDateHasPassed() {
        assertThat(SprintIndicators.of(START, END, ITEMS, END).lateItems()).isZero();
        assertThat(SprintIndicators.of(START, END, ITEMS, END.plusDays(1)).lateItems()).isEqualTo(3);
    }

    @Test
    void aStoryDoneAfterTheEndOrOnAnUnknownDayCountsOnTheLastDay() {
        List<WorkFact> closedLate = List.of(
                story(5, WorkItemState.DONE, END.plusDays(2)),
                story(3, WorkItemState.DONE, null));

        List<Integer> remaining = remaining(SprintIndicators.of(START, END, closedLate, END.plusDays(5)));

        assertThat(remaining.get(8)).isEqualTo(8);
        assertThat(remaining.get(9)).isZero();
    }

    @Test
    void withoutASprintEverythingIsEmpty() {
        SprintIndicators none = SprintIndicators.none();

        assertThat(none.progress()).isEqualTo(new SprintIndicators.Progress(0, 0, 0, 0));
        assertThat(none.burndown()).isEmpty();
        assertThat(none.byState()).containsOnlyKeys(SprintIndicators.COLUMNS).allSatisfy((state, count) ->
                assertThat(count).isZero());
        assertThat(none.lateItems()).isZero();
    }
}
