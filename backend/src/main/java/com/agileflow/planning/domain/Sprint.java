package com.agileflow.planning.domain;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.project.domain.Planning;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import java.util.Optional;

/**
 * A sprint of a release (US-15). Owns the rules that need only itself and its release: a trimmed name of 3 to 80
 * characters, an optional goal, at most four weeks inside the release's dates, a capacity of 1 to 999 story
 * points; it starts {@link SprintState#PLANNED}. The rules that compare it with the other sprints of the planning
 * are in {@link Schedule}.
 */
@Entity
@Table(name = "sprint")
public class Sprint implements Scheduled {

    public static final int MIN_NAME_LENGTH = PlanningRules.MIN_NAME_LENGTH;
    public static final int MAX_NAME_LENGTH = PlanningRules.MAX_NAME_LENGTH;
    public static final int MAX_GOAL_LENGTH = 500;
    /** Scrum caps a sprint at one month; four weeks keeps every sprint the same length. */
    public static final int MAX_DAYS = 28;
    public static final int MIN_CAPACITY = 1;
    public static final int MAX_CAPACITY = 999;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "release_id", nullable = false, updatable = false)
    private Release release;

    /** Always the release's planning: names are unique, and sprints apart, in the whole project. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "planning_id", nullable = false, updatable = false)
    private Planning planning;

    @Column(nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(length = MAX_GOAL_LENGTH)
    private String goal;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SprintState state;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Sprint() {
        // for JPA
    }

    /** A planned sprint of {@code release}, checked against the release's dates. */
    public Sprint(Release release, SprintDetails details) {
        this.release = Objects.requireNonNull(release, "release");
        Objects.requireNonNull(details, "details");
        this.planning = release.getPlanning();
        this.name = PlanningRules.name(details.name());
        this.goal = goal(details.goal());
        checkDates(release, details.startDate(), details.endDate());
        this.startDate = details.startDate();
        this.endDate = details.endDate();
        this.capacity = capacity(details.capacity());
        this.state = SprintState.PLANNED;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    @Override
    public String kind() {
        return "sprint";
    }

    /**
     * Items are planned in and taken out of a sprint that has not started (US-16): once started, its content is
     * what the team committed to.
     *
     * @throws ConflictException on {@code state} for an active or closed sprint
     */
    public void requireOpenForPlanning() {
        if (state != SprintState.PLANNED) {
            throw new ConflictException("state", "Sprint \"" + name + "\" is " + state
                    + "; items are planned only in a sprint that has not started");
        }
    }

    /**
     * Planned → Active (US-17), when no other sprint of the project is active, the sprint holds at least one story
     * and its load fits its capacity (equal is fine). The checks run in that order.
     *
     * @param load the story points planned in this sprint
     * @param storyCount how many stories are planned in it
     * @param activeSprint the project's active sprint, if any
     * @throws ConflictException on {@code state} or {@code load}, naming the reason
     */
    public void start(int load, int storyCount, Optional<Sprint> activeSprint) {
        if (state != SprintState.PLANNED) {
            throw new ConflictException("state", "Sprint \"" + name + "\" is " + state + "; only a planned sprint starts");
        }
        activeSprint.filter(active -> active != this).ifPresent(active -> {
            throw new ConflictException("state", "Sprint \"" + active.getName()
                    + "\" is still active: close it before starting another one");
        });
        if (storyCount == 0) {
            throw new ConflictException("load", "Plan at least one story before starting the sprint");
        }
        if (load > capacity) {
            throw new ConflictException("load", load + " points planned for a capacity of " + capacity
                    + ": take " + (load - capacity) + " points out");
        }
        state = SprintState.ACTIVE;
    }

    /**
     * Active → Closed (US-18): the sprint is over and never changes again. The caller sends its unfinished items
     * back to the backlog in the same transaction.
     *
     * @throws ConflictException on {@code state} for a sprint that is not active
     */
    public void close() {
        if (state != SprintState.ACTIVE) {
            throw new ConflictException("state", "Sprint \"" + name + "\" is " + state + "; only the active sprint closes");
        }
        state = SprintState.CLOSED;
    }

    /** Whether the sprint is the project's active one (US-17). */
    public boolean isActive() {
        return state == SprintState.ACTIVE;
    }

    private static String goal(String rawGoal) {
        if (rawGoal == null || rawGoal.isBlank()) {
            return null;
        }
        String trimmed = rawGoal.trim();
        if (trimmed.length() > MAX_GOAL_LENGTH) {
            throw new BusinessRuleException("goal", "Goal must be at most 500 characters");
        }
        return trimmed;
    }

    private static void checkDates(Release release, LocalDate start, LocalDate end) {
        PlanningRules.dates(start, end);
        if (ChronoUnit.DAYS.between(start, end) >= MAX_DAYS) {
            throw new BusinessRuleException("endDate", "A sprint lasts at most 4 weeks (28 days)");
        }
        PlanningRules.within(start, end, release.getStartDate(), release.getEndDate(), "release");
    }

    private static int capacity(Integer capacity) {
        if (capacity == null) {
            throw new BusinessRuleException("capacity", "Capacity is required");
        }
        if (capacity < MIN_CAPACITY || capacity > MAX_CAPACITY) {
            throw new BusinessRuleException("capacity", "Capacity must be between 1 and 999 story points");
        }
        return capacity;
    }

    public Long getId() {
        return id;
    }

    public Release getRelease() {
        return release;
    }

    public Planning getPlanning() {
        return planning;
    }

    @Override
    public String getName() {
        return name;
    }

    public String getGoal() {
        return goal;
    }

    @Override
    public LocalDate getStartDate() {
        return startDate;
    }

    @Override
    public LocalDate getEndDate() {
        return endDate;
    }

    public int getCapacity() {
        return capacity;
    }

    public SprintState getState() {
        return state;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
