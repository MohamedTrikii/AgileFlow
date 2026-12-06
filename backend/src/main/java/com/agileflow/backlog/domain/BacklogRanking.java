package com.agileflow.backlog.domain;

import com.agileflow.common.error.BusinessRuleException;
import java.util.ArrayList;
import java.util.List;

/**
 * Order of the items that share a parent (US-11): ranks run from 0 without gaps, and moving an item shifts
 * the others between its old and new place.
 */
public final class BacklogRanking {

    private BacklogRanking() {}

    /**
     * Moves {@code item} to {@code target} among {@code siblings} (the whole group, in its current order) and
     * renumbers the group from 0. Returns the group in its new order.
     */
    public static List<WorkItem> move(List<WorkItem> siblings, WorkItem item, int target) {
        if (!siblings.contains(item)) {
            throw new IllegalArgumentException("The item is not in this sibling group");
        }
        if (target < 0 || target >= siblings.size()) {
            throw new BusinessRuleException(
                    "rank", "Rank must be between 0 and " + (siblings.size() - 1) + " for this group");
        }
        List<WorkItem> ordered = new ArrayList<>(siblings);
        ordered.remove(item);
        ordered.add(target, item);
        renumber(ordered);
        return List.copyOf(ordered);
    }

    private static void renumber(List<WorkItem> ordered) {
        for (int position = 0; position < ordered.size(); position++) {
            ordered.get(position).rankAt(position);
        }
    }
}
