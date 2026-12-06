package com.agileflow.backlog.domain;

import java.util.Optional;

/** Kinds of backlog items, from the largest to the smallest, each knowing which type it sits under. */
public enum WorkItemType {
    EPIC("an epic", null),
    FEATURE("a feature", EPIC),
    USER_STORY("a user story", FEATURE),
    TASK("a task", USER_STORY);

    private final String label;
    private final WorkItemType allowedParent;

    WorkItemType(String label, WorkItemType allowedParent) {
        this.label = label;
        this.allowedParent = allowedParent;
    }

    /** The only type this one may be placed under; empty when it sits directly in the project backlog. */
    public Optional<WorkItemType> allowedParent() {
        return Optional.ofNullable(allowedParent);
    }

    /** Whether an item of this type may be placed under {@code parent} ({@code null}: no parent). */
    public boolean canBePlacedUnder(WorkItemType parent) {
        return allowedParent == parent;
    }

    /**
     * Whether only the product owner (or an administrator) creates and edits items of this type. Tasks are
     * not: any team member splits a story into tasks (US-09).
     */
    public boolean isOwnedByProductOwner() {
        return this != TASK;
    }

    /** Lower-case name with its article, for messages: "a user story". */
    public String label() {
        return label;
    }
}
