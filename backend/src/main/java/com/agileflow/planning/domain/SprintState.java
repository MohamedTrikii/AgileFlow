package com.agileflow.planning.domain;

/** Where a sprint stands (US-15). Each state is reached by one story only. */
public enum SprintState {
    /** Created, items may be planned in it (US-15, US-16). */
    PLANNED,
    /** Started; at most one per project (US-17). */
    ACTIVE,
    /** Finished; its unfinished items went back to the backlog (US-18). */
    CLOSED
}
