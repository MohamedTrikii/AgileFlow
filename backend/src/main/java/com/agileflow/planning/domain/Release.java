package com.agileflow.planning.domain;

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
import java.util.Objects;

/**
 * A release of a project's planning (US-14). Owns the rules that need only itself and its project: a trimmed
 * name of 3 to 80 characters, an end strictly after the start, both dates inside the project's dates. The rules
 * that compare it with the other releases of the planning are in {@link Schedule}.
 */
@Entity
@Table(name = "project_release")
public class Release implements Scheduled {

    public static final int MIN_NAME_LENGTH = PlanningRules.MIN_NAME_LENGTH;
    public static final int MAX_NAME_LENGTH = PlanningRules.MAX_NAME_LENGTH;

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
        this.name = PlanningRules.name(name);
        PlanningRules.dates(startDate, endDate);
        Project project = planning.getProject();
        PlanningRules.within(startDate, endDate, project.getStartDate(), project.getEndDate(), "project");
        this.startDate = startDate;
        this.endDate = endDate;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    @Override
    public String kind() {
        return "release";
    }

    /** The length in whole weeks, rounded up: a release of 8 weeks less a weekend still reads 8 weeks. */
    public long lengthInWeeks() {
        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        return (days + 6) / 7;
    }

    public Long getId() {
        return id;
    }

    public Planning getPlanning() {
        return planning;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public LocalDate getStartDate() {
        return startDate;
    }

    @Override
    public LocalDate getEndDate() {
        return endDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
