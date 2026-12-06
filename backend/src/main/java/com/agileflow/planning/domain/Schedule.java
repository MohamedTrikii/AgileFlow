package com.agileflow.planning.domain;

import com.agileflow.common.error.ConflictException;
import java.util.List;

/**
 * The rules between the releases, or between the sprints, of one planning (US-14, US-15): names are unique once
 * case is ignored, and no two share a day. The caller passes all the others of the planning, read under the
 * planning's lock, so that two requests cannot both pass the check.
 */
public final class Schedule {

    private Schedule() {
    }

    /**
     * Checks that {@code candidate} fits among {@code others}.
     *
     * @throws ConflictException on {@code name} for a duplicate name, on {@code startDate} for an overlap
     */
    public static void checkFits(List<? extends Scheduled> others, Scheduled candidate) {
        for (Scheduled other : others) {
            if (other.hasSameNameAs(candidate)) {
                throw new ConflictException("name", "A " + other.kind() + " named \"" + other.getName()
                        + "\" already exists in this project");
            }
        }
        for (Scheduled other : others) {
            if (other.overlaps(candidate)) {
                throw new ConflictException("startDate", "Overlaps the " + other.kind() + " \"" + other.getName()
                        + "\" (" + other.getStartDate() + " to " + other.getEndDate() + "); "
                        + other.kind() + "s cannot share a day");
            }
        }
    }
}
