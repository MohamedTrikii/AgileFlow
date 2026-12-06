package com.agileflow.backlog.domain;

/**
 * Keeps the backlog tree clean: epic → feature → user story → task. Call it before creating an item
 * or moving it under another parent; the rule itself lives in {@link WorkItemType}.
 */
public final class HierarchyValidator {

    private HierarchyValidator() {}

    /**
     * Checks that an item of type {@code child} may be placed under a parent of type {@code parent}.
     *
     * @param parent the parent's type, or {@code null} when the item has no parent
     * @throws HierarchyViolationException when the parent type is not the allowed one
     */
    public static void checkParent(WorkItemType child, WorkItemType parent) {
        if (child.canBePlacedUnder(parent)) {
            return;
        }
        throw new HierarchyViolationException(messageFor(child, parent));
    }

    private static String messageFor(WorkItemType child, WorkItemType parent) {
        String subject = capitalize(child.label());
        return child.allowedParent()
                .map(expected -> parent == null
                        ? subject + " must be placed under " + expected.label()
                        : subject + " must be placed under " + expected.label() + ", not under " + parent.label())
                .orElse(subject + " cannot have a parent: it sits directly in the project backlog");
    }

    private static String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
