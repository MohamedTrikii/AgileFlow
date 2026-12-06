package com.agileflow.backlog.domain;

/**
 * The editable fields of a backlog item, as given by the user (checked by {@link WorkItem}). Story points
 * and acceptance criteria only apply to a user story (US-08).
 */
public record WorkItemContent(
        String title, String description, Priority priority, Integer storyPoints, String acceptanceCriteria) {

    /** Content without the user story fields (epics, features, tasks). */
    public static WorkItemContent of(String title, String description, Priority priority) {
        return new WorkItemContent(title, description, priority, null, null);
    }
}
