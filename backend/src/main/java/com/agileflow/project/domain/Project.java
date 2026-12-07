package com.agileflow.project.domain;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.domain.TeamMember;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * A project of one team (US-05). Owns its invariants: a normalised name and key, an end date not
 * before the start date, and exactly one {@link Planning} created with it.
 */
@Entity
@Table(name = "project")
public class Project {

    public static final int MIN_NAME_LENGTH = 3;
    public static final int MAX_NAME_LENGTH = 120;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;
    /** 2–10 letters or digits, starting with a letter (checked on the upper-cased key). */
    public static final String KEY_PATTERN = "^[A-Z][A-Z0-9]{1,9}$";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(name = "project_key", nullable = false, unique = true, length = 10)
    private String key;

    @Column(length = MAX_DESCRIPTION_LENGTH)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectStatus status;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false, updatable = false)
    private Team team;

    @OneToOne(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    private Planning planning;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Project() {
        // for JPA
    }

    /** A new project belongs to {@code team} and always comes with its planning. */
    public Project(Team team, ProjectDetails details) {
        this.team = Objects.requireNonNull(team, "team");
        this.planning = new Planning(this);
        apply(details);
    }

    /** Replaces the editable fields after checking the project's rules. */
    public void update(ProjectDetails details) {
        apply(details);
    }

    private void apply(ProjectDetails details) {
        Objects.requireNonNull(details, "details");
        checkDates(details.startDate(), details.endDate());
        this.name = normalizeName(details.name());
        this.key = normalizeKey(details.key());
        this.description = blankToNull(details.description());
        this.status = details.status() == null ? ProjectStatus.PLANNED : details.status();
        this.startDate = details.startDate();
        this.endDate = details.endDate();
    }

    /** Keys are compared case-insensitively: always stored in upper case. */
    public static String normalizeKey(String rawKey) {
        String key = Objects.requireNonNull(rawKey, "key").trim().toUpperCase(Locale.ROOT);
        if (!key.matches(KEY_PATTERN)) {
            throw new BusinessRuleException("key", "Key must be 2 to 10 letters or digits and start with a letter");
        }
        return key;
    }

    /** Whether the user may edit or delete this project: its team's project manager. */
    public boolean isManagedBy(Long userId) {
        return team.isProjectManager(userId);
    }

    /** Whether the user is the product owner of this project's team (owns its backlog, US-07). */
    public boolean hasProductOwner(Long userId) {
        return team.holds(userId, ProjectRole.PRODUCT_OWNER);
    }

    /** Whether the user is the team lead of this project's team (plans its releases, US-14). */
    public boolean hasTeamLead(Long userId) {
        return team.holds(userId, ProjectRole.TEAM_LEAD);
    }

    /**
     * The user, if an active member of this project's team: who may be given work (US-19). Empty for an unknown
     * user, someone outside the team or a deactivated account alike.
     */
    public Optional<AppUser> activeMember(Long userId) {
        return team.findMemberByUserId(userId).map(TeamMember::getUser).filter(AppUser::isActive);
    }

    /** Whether the user may see this project: a member of its team. */
    public boolean isVisibleTo(Long userId) {
        return team.findMemberByUserId(userId).isPresent();
    }

    private static String normalizeName(String rawName) {
        String trimmed = Objects.requireNonNull(rawName, "name").trim();
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            throw new BusinessRuleException(
                    "name", "Name must be between " + MIN_NAME_LENGTH + " and " + MAX_NAME_LENGTH + " characters");
        }
        return trimmed;
    }

    private static void checkDates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BusinessRuleException("endDate", "End date must be on or after the start date");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getKey() {
        return key;
    }

    public String getDescription() {
        return description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Team getTeam() {
        return team;
    }

    public Planning getPlanning() {
        return planning;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
