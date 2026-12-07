package com.agileflow.dashboard.domain;

import com.agileflow.backlog.domain.WorkItemState;
import com.agileflow.backlog.domain.WorkItemType;
import java.time.LocalDate;

/**
 * What the dashboard needs to know about a story or a task of a sprint (US-23).
 *
 * @param points the story points of a story; 0 for a task
 * @param doneOn the UTC day it reached Done (US-22); null while it is not Done
 */
public record WorkFact(WorkItemType type, WorkItemState state, int points, LocalDate doneOn) {

    boolean isStory() {
        return type == WorkItemType.USER_STORY;
    }

    boolean isDone() {
        return state == WorkItemState.DONE;
    }

    /**
     * Whether it was Done by the end of {@code day} of a sprint ending on {@code end}. Done after the end (a sprint
     * closed late) or on an unknown day counts on the last day, so a sprint ends at what it delivered.
     */
    boolean doneBy(LocalDate day, LocalDate end) {
        if (!isDone()) {
            return false;
        }
        LocalDate counted = doneOn == null || doneOn.isAfter(end) ? end : doneOn;
        return !counted.isAfter(day);
    }
}
