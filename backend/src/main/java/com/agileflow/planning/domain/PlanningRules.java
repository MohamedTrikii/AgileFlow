package com.agileflow.planning.domain;

import com.agileflow.common.error.BusinessRuleException;
import java.time.LocalDate;

/** Checks shared by releases and sprints (US-14, US-15). */
final class PlanningRules {

    static final int MIN_NAME_LENGTH = 3;
    static final int MAX_NAME_LENGTH = 80;
    /** Dates outside these bounds are mistakes, and some would not even fit in the database. */
    static final LocalDate EARLIEST_DATE = LocalDate.of(2000, 1, 1);
    static final LocalDate LATEST_DATE = LocalDate.of(2999, 12, 31);

    private PlanningRules() {
    }

    /** The trimmed name, 3 to 80 characters. */
    static String name(String rawName) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.isEmpty()) {
            throw new BusinessRuleException("name", "Name is required");
        }
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            throw new BusinessRuleException("name", "Name must be between 3 and 80 characters");
        }
        return trimmed;
    }

    /** Both dates set, within the supported years, the end strictly after the start. */
    static void dates(LocalDate start, LocalDate end) {
        date("startDate", "Start date", start);
        date("endDate", "End date", end);
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("endDate", "End date must be after the start date");
        }
    }

    /** The start on or after {@code from} and the end on or before {@code to}; a null bound is open. */
    static void within(LocalDate start, LocalDate end, LocalDate from, LocalDate to, String what) {
        if (from != null && start.isBefore(from)) {
            throw new BusinessRuleException("startDate",
                    "Start date must be on or after the " + what + "'s start date (" + from + ")");
        }
        if (to != null && end.isAfter(to)) {
            throw new BusinessRuleException("endDate",
                    "End date must be on or before the " + what + "'s end date (" + to + ")");
        }
    }

    private static void date(String field, String label, LocalDate date) {
        if (date == null) {
            throw new BusinessRuleException(field, label + " is required");
        }
        if (date.isBefore(EARLIEST_DATE) || date.isAfter(LATEST_DATE)) {
            throw new BusinessRuleException(field, label + " must be between " + EARLIEST_DATE + " and " + LATEST_DATE);
        }
    }
}
