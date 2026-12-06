package com.agileflow.planning.domain;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Something of the planning that has a name and covers whole days, both dates included: a release (US-14) or a
 * sprint (US-15). {@link Schedule} keeps those of a project apart.
 */
public interface Scheduled {

    /** What it is, in a message: "release" or "sprint". */
    String kind();

    String getName();

    LocalDate getStartDate();

    LocalDate getEndDate();

    /** Whether the two share at least one day. */
    default boolean overlaps(Scheduled other) {
        return !getStartDate().isAfter(other.getEndDate()) && !other.getStartDate().isAfter(getEndDate());
    }

    /** Whether the two names are the same once case is ignored, as the database's unique indexes see them. */
    default boolean hasSameNameAs(Scheduled other) {
        return getName().toLowerCase(Locale.ROOT).equals(other.getName().toLowerCase(Locale.ROOT));
    }
}
