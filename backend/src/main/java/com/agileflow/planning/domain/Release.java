package com.agileflow.planning.domain;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.project.domain.Planning;
import com.agileflow.project.domain.Project;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Objects;

/**
 * A release of a project's planning (US-14). Owns the rules that need only itself and its project: a trimmed
 * name of 3 to 80 characters, an end strictly after the start, both dates inside the project's dates. The rules
 * that compare it with the other releases of the planning are in {@link ReleasePlan}.
 */
@Entity
@Table(name = "project_release")
public class Release {

    public static final int MIN_NAME_LENGTH = 3;
    public static final int MAX_NAME_LENGTH = 80;
    /** Dates outside these bounds are mistakes, and some would not even fit in the database. */
    public static final LocalDate EARLIEST_DATE = LocalDate.of(2000, 1, 1);
    public static final LocalDate LATEST_DATE = LocalDate.of(2999, 12, 31);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "planning_id", nullable = false, updatable = false)
    private Planning planning;

    @Column(nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Release() {
        // for JPA
    }

    /** A release of {@code planning}, checked against its project's dates. */
    public Release(Planning planning, String name, LocalDate startDate, LocalDate endDate) {
        this.planning = Objects.requireNonNull(planning, "planning");
        this.name = normalizeName(name);
        checkDates(planning.getProject(), startDate, endDate);
        this.startDate = startDate;
        this.endDate = endDate;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    /** Whether this release and {@code other} share at least one day: both dates are inclusive. */
    public boolean overlaps(Release other) {
        return !startDate.isAfter(other.endDate) && !other.startDate.isAfter(endDate);
    }

    /** Whether the two names are the same once case is ignored, as the database's unique index sees them. */
    public boolean hasSameNameAs(Release other) {
        return nameKey().equals(other.nameKey());
    }

    /** The length in whole weeks, rounded up: a release of 8 weeks less a weekend still reads 8 weeks. */
    public long lengthInWeeks() {
        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        return (days + 6) / 7;
    }

    private String nameKey() {
        return name.toLowerCase(Locale.ROOT);
    }

    private static String normalizeName(String rawName) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.isEmpty()) {
            throw new BusinessRuleException("name", "Name is required");
        }
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            throw new BusinessRuleException("name", "Name must be between 3 and 80 characters");
        }
        return trimmed;
    }

    private static void checkDates(Project project, LocalDate start, LocalDate end) {
        checkBounds("startDate", "Start date", start);
        checkBounds("endDate", "End date", end);
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("endDate", "End date must be after the start date");
        }
        if (project.getStartDate() != null && start.isBefore(project.getStartDate())) {
            throw new BusinessRuleException("startDate",
                    "Start date must be on or after the project's start date (" + project.getStartDate() + ")");
        }
        if (project.getEndDate() != null && end.isAfter(project.getEndDate())) {
            throw new BusinessRuleException("endDate",
                    "End date must be on or before the project's end date (" + project.getEndDate() + ")");
        }
    }

    private static void checkBounds(String field, String label, LocalDate date) {
        if (date == null) {
            throw new BusinessRuleException(field, label + " is required");
        }
        if (date.isBefore(EARLIEST_DATE) || date.isAfter(LATEST_DATE)) {
            throw new BusinessRuleException(field, label + " must be between " + EARLIEST_DATE + " and " + LATEST_DATE);
        }
    }

    public Long getId() {
        return id;
    }

    public Planning getPlanning() {
        return planning;
    }

    public String getName() {
        return name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
