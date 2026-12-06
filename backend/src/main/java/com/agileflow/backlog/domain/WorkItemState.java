package com.agileflow.backlog.domain;

/**
 * Where a backlog item is in its life cycle (spec US-13). Every item starts {@link #NEW}; epics and features
 * stay there, a task is never {@link #READY}, and a user story goes through every state.
 */
public enum WorkItemState {
    /** Written, not yet ready to be planned. */
    NEW,
    /** Meets the Definition of Ready; may be planned in a sprint (US-13). */
    READY,
    /** Planned in a sprint, not started (US-16). */
    TO_DO,
    /** Being worked on (US-21). */
    IN_PROGRESS,
    /** Finished, waiting for the product owner (US-21). */
    IN_REVIEW,
    /** Accepted by the product owner; never changes again (US-22). */
    DONE
}
