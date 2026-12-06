package com.agileflow.backlog.domain;

import java.math.BigDecimal;

/**
 * The editable fields of a backlog item, as given by the user (checked by {@link WorkItem}). Story points
 * and acceptance criteria only apply to a user story (US-08), remaining hours only to a task (US-09).
 */
public record WorkItemContent(
        String title,
        String description,
        Priority priority,
        Integer storyPoints,
        String acceptanceCriteria,
        BigDecimal remainingHours) {

    /** Content without the type-specific fields (epics and features). */
    public static WorkItemContent of(String title, String description, Priority priority) {
        return new WorkItemContent(title, description, priority, null, null, null);
    }
}
