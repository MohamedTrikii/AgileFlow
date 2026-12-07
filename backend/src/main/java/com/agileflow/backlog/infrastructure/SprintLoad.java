package com.agileflow.backlog.infrastructure;

/** The story points planned in one sprint (US-16). */
public interface SprintLoad {

    Long getSprintId();

    Long getPoints();
}
