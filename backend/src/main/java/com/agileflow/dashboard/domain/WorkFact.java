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

    /** Whether it was Done by the end of {@code day}. */
    boolean doneBy(LocalDate day) {
        return isDone() && doneOn != null && !doneOn.isAfter(day);
    }
}
