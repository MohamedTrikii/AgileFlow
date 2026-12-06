package com.agileflow.planning.domain;

import com.agileflow.common.error.ConflictException;
import java.util.List;

/**
 * The rules between the releases of one planning (US-14): names are unique once case is ignored, and no two
 * releases share a day. The caller passes every release of the planning, read under the planning's lock, so
 * that two requests cannot both pass the check.
 */
public final class ReleasePlan {

    private ReleasePlan() {
    }

    /**
     * Checks that {@code candidate} fits among {@code releases}, the other releases of its planning.
     *
     * @throws ConflictException on {@code name} for a duplicate name, on {@code startDate} for an overlap
     */
    public static void checkFits(List<Release> releases, Release candidate) {
        for (Release other : releases) {
            if (other.hasSameNameAs(candidate)) {
                throw new ConflictException("name",
                        "A release named \"" + other.getName() + "\" already exists in this project");
            }
        }
        for (Release other : releases) {
            if (other.overlaps(candidate)) {
                throw new ConflictException("startDate", "Overlaps the release \"" + other.getName() + "\" ("
                        + other.getStartDate() + " to " + other.getEndDate() + "); releases cannot share a day");
            }
        }
    }
}
