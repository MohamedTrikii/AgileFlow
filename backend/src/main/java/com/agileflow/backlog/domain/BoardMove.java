package com.agileflow.backlog.domain;

import java.util.Optional;

/**
 * A move of a story or a task one column forward or back on the board (US-21). Accepting a story, In review to
 * Done, is the product owner's (US-22): it is not a board move; a task's own last step is.
 */
public enum BoardMove {
    FORWARD,
    BACK;

    /** Where an item of {@code type} in {@code state} goes with this move, if it may. */
    public Optional<WorkItemState> target(WorkItemType type, WorkItemState state) {
        return Optional.ofNullable(switch (this) {
            case FORWARD -> switch (state) {
                case TO_DO -> WorkItemState.IN_PROGRESS;
                case IN_PROGRESS -> WorkItemState.IN_REVIEW;
                case IN_REVIEW -> type == WorkItemType.TASK ? WorkItemState.DONE : null;
                default -> null;
            };
            case BACK -> switch (state) {
                case IN_PROGRESS -> WorkItemState.TO_DO;
                case IN_REVIEW -> WorkItemState.IN_PROGRESS;
                default -> null;
            };
        });
    }

    public String label() {
        return this == FORWARD ? "forward" : "back";
    }
}
