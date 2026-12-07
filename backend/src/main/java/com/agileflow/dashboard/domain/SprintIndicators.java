package com.agileflow.dashboard.domain;

import com.agileflow.backlog.domain.WorkItemState;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The indicators of a sprint on a given day (US-23): progress in points and stories, the burndown day by day, the
 * items per board column and the items late once the sprint is over.
 */
public record SprintIndicators(
        Progress progress, List<BurndownDay> burndown, Map<WorkItemState, Long> byState, long lateItems) {

    /** The board columns, in order; every one is counted, even at 0. */
    public static final List<WorkItemState> COLUMNS =
            List.of(WorkItemState.TO_DO, WorkItemState.IN_PROGRESS, WorkItemState.IN_REVIEW, WorkItemState.DONE);

    /** Done against total, in points and in stories. */
    public record Progress(int donePoints, int totalPoints, long doneStories, long totalStories) {}

    /**
     * One day of the burndown.
     *
     * @param remaining the points not yet Done at the end of the day; null after today
     * @param ideal the straight line from the total on the first day to 0 on the last, to one decimal
     */
    public record BurndownDay(LocalDate date, Integer remaining, double ideal) {}

    /** Nothing to show: no sprint has started. */
    public static SprintIndicators none() {
        return new SprintIndicators(new Progress(0, 0, 0, 0), List.of(), emptyColumns(), 0);
    }

    /** The indicators of a sprint from {@code start} to {@code end} holding {@code items}, as of {@code today}. */
    public static SprintIndicators of(LocalDate start, LocalDate end, List<WorkFact> items, LocalDate today) {
        List<WorkFact> stories = items.stream().filter(WorkFact::isStory).toList();
        int total = stories.stream().mapToInt(WorkFact::points).sum();
        int done = stories.stream().filter(WorkFact::isDone).mapToInt(WorkFact::points).sum();
        Progress progress = new Progress(done, total, stories.stream().filter(WorkFact::isDone).count(), stories.size());

        Map<WorkItemState, Long> byState = emptyColumns();
        items.forEach(item -> byState.computeIfPresent(item.state(), (state, count) -> count + 1));

        long late = today.isAfter(end) ? items.stream().filter(item -> !item.isDone()).count() : 0;
        return new SprintIndicators(progress, burndown(start, end, stories, total, today), byState, late);
    }

    private static List<BurndownDay> burndown(
            LocalDate start, LocalDate end, List<WorkFact> stories, int total, LocalDate today) {
        List<BurndownDay> days = new ArrayList<>();
        long last = end.toEpochDay() - start.toEpochDay();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            LocalDate current = day;
            Integer remaining = day.isAfter(today) ? null
                    : total - stories.stream().filter(story -> story.doneBy(current, end)).mapToInt(WorkFact::points).sum();
            long index = day.toEpochDay() - start.toEpochDay();
            double ideal = last == 0 ? 0 : Math.round(total * (last - index) * 10.0 / last) / 10.0;
            days.add(new BurndownDay(day, remaining, ideal));
        }
        return days;
    }

    private static Map<WorkItemState, Long> emptyColumns() {
        Map<WorkItemState, Long> columns = new LinkedHashMap<>();
        COLUMNS.forEach(state -> columns.put(state, 0L));
        return columns;
    }
}
