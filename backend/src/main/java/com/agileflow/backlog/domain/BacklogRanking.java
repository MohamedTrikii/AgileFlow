package com.agileflow.backlog.domain;

import com.agileflow.common.error.BusinessRuleException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Order of the items that share a parent (US-11): ranks run from 0 without gaps, and moving an item shifts
 * the others between its old and new place.
 */
public final class BacklogRanking {

    private static final Comparator<WorkItem> BY_RANK =
            Comparator.comparingInt(WorkItem::getRank).thenComparing(WorkItem::getId, Comparator.nullsLast(Long::compare));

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

    /**
     * The whole backlog of a project read from top to bottom (US-16): each epic by rank, then each of its features
     * by rank, and so on down, every item right after its parent.
     */
    public static List<WorkItem> inBacklogOrder(List<WorkItem> backlog) {
        Map<Long, List<WorkItem>> childrenOf = new HashMap<>();
        List<WorkItem> roots = new ArrayList<>();
        for (WorkItem item : backlog) {
            if (item.parentId() == null) {
                roots.add(item);
            } else {
                childrenOf.computeIfAbsent(item.parentId(), id -> new ArrayList<>()).add(item);
            }
        }
        List<WorkItem> ordered = new ArrayList<>(backlog.size());
        appendInOrder(roots, childrenOf, ordered);
        return List.copyOf(ordered);
    }

    private static void appendInOrder(List<WorkItem> group, Map<Long, List<WorkItem>> childrenOf, List<WorkItem> out) {
        group.stream().sorted(BY_RANK).forEach(item -> {
            out.add(item);
            appendInOrder(childrenOf.getOrDefault(item.getId(), List.of()), childrenOf, out);
        });
    }

    private static void renumber(List<WorkItem> ordered) {
        for (int position = 0; position < ordered.size(); position++) {
            ordered.get(position).rankAt(position);
        }
    }
}
