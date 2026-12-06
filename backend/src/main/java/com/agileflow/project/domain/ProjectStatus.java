package com.agileflow.project.domain;

/** Life-cycle state of a project; a new project is {@link #PLANNED}. */
public enum ProjectStatus {
    PLANNED,
    ACTIVE,
    ON_HOLD,
    COMPLETED,
    ARCHIVED
}
