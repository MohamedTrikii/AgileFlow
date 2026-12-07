package com.agileflow.backlog.domain;

import com.agileflow.common.error.ApiError;
import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.project.domain.Project;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * An item of a project backlog: epic, feature, user story or task (US-07). Its type and parent are
 * fixed at creation and follow the hierarchy of US-10; the parent is always in the same project.
 */
@Entity
@Table(name = "work_item")
public class WorkItem {

    public static final int MIN_TITLE_LENGTH = 3;
    public static final int MAX_TITLE_LENGTH = 200;
    public static final int MAX_DESCRIPTION_LENGTH = 4000;
    public static final int MAX_ACCEPTANCE_CRITERIA_LENGTH = 4000;
    /** Fibonacci scale; above 8 the team splits the story (Definition of Ready). */
    public static final Set<Integer> STORY_POINTS = Set.of(1, 2, 3, 5, 8, 13);
    public static final BigDecimal MAX_REMAINING_HOURS = new BigDecimal("999.5");
    private static final BigDecimal HALF_HOUR = new BigDecimal("0.5");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, updatable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", updatable = false)
    private WorkItem parent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private WorkItemType type;

    @Column(nullable = false, length = MAX_TITLE_LENGTH)
    private String title;

    @Column(length = MAX_DESCRIPTION_LENGTH)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WorkItemState state = WorkItemState.NEW;

    @Column(name = "story_points")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer storyPoints;

    @Column(name = "acceptance_criteria", length = MAX_ACCEPTANCE_CRITERIA_LENGTH)
    private String acceptanceCriteria;

    @Column(name = "remaining_hours", precision = 4, scale = 1)
    private BigDecimal remainingHours;

    /** Position among the siblings, from 0 (US-11); kept gapless by {@link BacklogRanking}. */
    @Column(nullable = false)
    private int rank;

    /** Who works on a story or a task (US-19); an active member of the project's team when assigned. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private AppUser assignee;

    /** Who takes over from the assignee (US-19); never alone, never the assignee. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "backup_id")
    private AppUser backup;

    /**
     * The sprint the item is planned in (US-16), by id: the backlog does not depend on the planning. Set exactly
     * when the state is past READY.
     */
    @Column(name = "sprint_id")
    private Long sprintId;

    /** When the item reached DONE (US-22): a story accepted, a task finished. Null before. */
    @Column(name = "done_at")
    private Instant doneAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WorkItem() {
        // for JPA
    }

    /**
     * A new item of {@code type} in the backlog of {@code project}, under {@code parent} ({@code null}
     * for an epic). It starts in state {@link WorkItemState#NEW}.
     */
    public WorkItem(Project project, WorkItemType type, WorkItem parent, WorkItemContent content) {
        this.project = Objects.requireNonNull(project, "project");
        this.type = Objects.requireNonNull(type, "type");
        HierarchyValidator.checkParent(type, parent == null ? null : parent.getType());
        if (parent != null && !parent.belongsTo(project)) {
            throw new HierarchyViolationException("The parent must be in the same project");
        }
        if (parent != null && parent.isDone()) {
            throw new ConflictException("state", "A Done story never changes: no task is added under it");
        }
        this.parent = parent;
        apply(content);
        if (type == WorkItemType.TASK) {
            followStory();
        }
    }

    /** Replaces the editable fields; type and parent never change. */
    public void edit(WorkItemContent content) {
        requireNotDone();
        apply(content);
    }

    private void apply(WorkItemContent content) {
        Objects.requireNonNull(content, "content");
        String criteria = blankToNull(content.acceptanceCriteria());
        checkStoryFields(content.storyPoints(), criteria);
        checkRemainingHours(content.remainingHours());
        if (state != WorkItemState.NEW) {
            requireDefinitionOfReady(content.storyPoints(), criteria,
                    "A story that is " + state + " must keep meeting the Definition of Ready");
        }
        this.title = normalizeTitle(content.title());
        this.description = blankToNull(content.description());
        this.priority = requirePriority(content.priority());
        this.storyPoints = content.storyPoints();
        this.acceptanceCriteria = criteria;
        this.remainingHours = content.remainingHours();
    }

    /** New → Ready (US-13): a user story that meets the Definition of Ready. */
    public void markReady() {
        if (type != WorkItemType.USER_STORY) {
            throw new ConflictException("state", "Only a user story can be marked Ready, not " + type.label());
        }
        requireState(WorkItemState.NEW, "be marked Ready");
        requireDefinitionOfReady(storyPoints, acceptanceCriteria, "The story does not meet the Definition of Ready");
        state = WorkItemState.READY;
    }

    /** Ready → New (US-13): the story needs more work before it can be planned. */
    public void backToNew() {
        requireState(WorkItemState.READY, "go back to New");
        state = WorkItemState.NEW;
    }

    /**
     * Ready → To do, in {@code sprint} (US-16): only a user story is planned; the caller then moves its tasks with
     * {@link #followStory()}. Whether the sprint still takes items is the sprint's own rule.
     */
    public void planIn(Long sprint) {
        Objects.requireNonNull(sprint, "sprint");
        if (type != WorkItemType.USER_STORY) {
            throw new ConflictException("state", "Only a user story is planned in a sprint, not " + type.label()
                    + (type == WorkItemType.TASK ? "; a task follows its story" : ""));
        }
        requireState(WorkItemState.READY, "be planned in a sprint");
        state = WorkItemState.TO_DO;
        sprintId = sprint;
    }

    /** To do → Ready, out of {@code sprint} (US-16); the caller then moves its tasks with {@link #followStory()}. */
    public void unplanFrom(Long sprint) {
        if (type != WorkItemType.USER_STORY || !Objects.equals(sprintId, sprint)) {
            throw new ConflictException("state", "This item is not a story planned in this sprint");
        }
        requireState(WorkItemState.TO_DO, "be taken out of its sprint");
        state = WorkItemState.READY;
        sprintId = null;
    }

    /**
     * Puts a task where its story is (US-16): in the story's sprint and To do when the story is planned, back in
     * the backlog and New when it is not. A task already started or done keeps its state.
     */
    public void followStory() {
        if (type != WorkItemType.TASK) {
            throw new IllegalStateException("Only a task follows its story");
        }
        Long storySprint = parent.getSprintId();
        if (storySprint != null && state == WorkItemState.NEW) {
            state = WorkItemState.TO_DO;
            sprintId = storySprint;
        } else if (storySprint == null && state == WorkItemState.TO_DO) {
            state = WorkItemState.NEW;
            sprintId = null;
        }
    }

    /**
     * Sends an unfinished item of a closing sprint back to the backlog (US-18): a story to Ready, so it can be
     * planned again, a task to New, with its story. A Done item stays in the sprint it was delivered in.
     */
    public void returnToBacklog() {
        if (sprintId == null || state == WorkItemState.DONE) {
            throw new IllegalStateException("Only an unfinished item of a sprint goes back to the backlog");
        }
        state = type == WorkItemType.USER_STORY ? WorkItemState.READY : WorkItemState.NEW;
        sprintId = null;
    }

    /**
     * Moves a story or a task of the active sprint one column on the board (US-21). {@code from} is the state the
     * caller saw: if the item has moved since, nothing changes. Who may move it is the caller's to check.
     */
    public void move(BoardMove move, WorkItemState from, Long activeSprint) {
        if (activeSprint == null || !isIn(activeSprint)) {
            throw new ConflictException("state", "Only an item of the active sprint moves on the board");
        }
        if (from != state) {
            throw new ConflictException("state", "This item has moved since your board was loaded: it is now " + state);
        }
        state = move.target(type, state).orElseThrow(() -> new ConflictException("state",
                "This item is " + state + " and cannot move " + move.label()
                        + (state == WorkItemState.IN_REVIEW && type == WorkItemType.USER_STORY
                                ? ": the product owner accepts it" : "")));
        if (state == WorkItemState.DONE) {
            doneAt = Instant.now();
        }
    }

    /**
     * The product owner accepts a story of the active sprint that is in review (US-22): it is Done and never changes
     * again. {@code openTasks} is the number of its tasks not yet Done, which must be none. Who may accept is the
     * caller's to check.
     */
    public void accept(long openTasks, Long activeSprint) {
        if (type != WorkItemType.USER_STORY) {
            throw new ConflictException("state", "Only a user story is accepted, not " + type.label());
        }
        if (activeSprint == null || !isIn(activeSprint)) {
            throw new ConflictException("state", "Only a story of the active sprint is accepted");
        }
        requireState(WorkItemState.IN_REVIEW, "be accepted");
        if (openTasks > 0) {
            throw new ConflictException("state", openTasks == 1 ? "1 task is not Done yet"
                    : openTasks + " tasks are not Done yet");
        }
        state = WorkItemState.DONE;
        doneAt = Instant.now();
    }

    /** Whether the item was accepted (US-22): it never changes again. */
    public boolean isDone() {
        return state == WorkItemState.DONE;
    }

    /** Whether the item is planned in {@code sprint}. */
    public boolean isIn(Long sprint) {
        return sprintId != null && sprintId.equals(sprint);
    }

    /**
     * Gives a story or a task an assignee and a backup, replacing the previous pair (US-19); two nulls clear
     * it. Both must be active members of the project's team, and the backup needs an assignee other than
     * themselves. An id that is not such a member is refused the same way whether the user exists or not.
     */
    public void assign(Long assigneeId, Long backupId) {
        requireNotDone();
        if (!isAssignable()) {
            throw new BusinessRuleException("assigneeId", "Only a user story or a task is assigned, not " + type.label());
        }
        if (backupId != null && assigneeId == null) {
            throw new BusinessRuleException("backupId", "Choose an assignee before a backup");
        }
        AppUser newAssignee = assigneeId == null ? null : requireActiveMember("assigneeId", "The assignee", assigneeId);
        AppUser newBackup = backupId == null ? null : requireActiveMember("backupId", "The backup", backupId);
        if (backupId != null && backupId.equals(assigneeId)) {
            throw new BusinessRuleException("backupId", "The backup must be someone other than the assignee");
        }
        this.assignee = newAssignee;
        this.backup = newBackup;
    }

    /**
     * Whether {@code userId} works on this item: its assignee or its backup (US-19). Only they move it on the
     * board (US-21).
     */
    public boolean isWorkedOnBy(Long userId) {
        return userId != null && (isUser(assignee, userId) || isUser(backup, userId));
    }

    private static boolean isUser(AppUser user, Long userId) {
        return user != null && userId.equals(user.getId());
    }

    /** Whether this type of item has an assignee and a backup: user stories and tasks (US-19). */
    public boolean isAssignable() {
        return type == WorkItemType.USER_STORY || type == WorkItemType.TASK;
    }

    private AppUser requireActiveMember(String field, String role, Long userId) {
        return project.activeMember(userId).orElseThrow(() -> new BusinessRuleException(
                field, role + " must be an active member of this project's team"));
    }

    private void requireNotDone() {
        if (state == WorkItemState.DONE) {
            throw new ConflictException("state", "A Done item never changes");
        }
    }

    private void requireState(WorkItemState expected, String action) {
        if (state != expected) {
            throw new ConflictException("state", "Only a " + expected + " item can " + action + "; this one is " + state);
        }
    }

    private static void requireDefinitionOfReady(Integer points, String criteria, String message) {
        List<ApiError.FieldError> gaps = DefinitionOfReady.gaps(points, criteria);
        if (!gaps.isEmpty()) {
            throw new ConflictException(message, gaps);
        }
    }

    /** Only a user story is estimated in story points and carries acceptance criteria (US-08). */
    private void checkStoryFields(Integer points, String criteria) {
        if (type != WorkItemType.USER_STORY) {
            if (points != null) {
                throw new BusinessRuleException("storyPoints", "Only a user story has story points");
            }
            if (criteria != null) {
                throw new BusinessRuleException("acceptanceCriteria", "Only a user story has acceptance criteria");
            }
            return;
        }
        if (points != null && !STORY_POINTS.contains(points)) {
            throw new BusinessRuleException("storyPoints", "Story points must be one of 1, 2, 3, 5, 8, 13");
        }
    }

    /**
     * A task always carries its remaining work, from 0 to 999.5 hours in half-hour steps; no other type
     * has one (US-09).
     */
    private void checkRemainingHours(BigDecimal hours) {
        if (type != WorkItemType.TASK) {
            if (hours != null) {
                throw new BusinessRuleException("remainingHours", "Only a task has remaining hours");
            }
            return;
        }
        if (hours == null) {
            throw new BusinessRuleException("remainingHours", "Remaining hours are required for a task");
        }
        // The scale is checked before remainder(), so a value such as 1E-999999999 never reaches the division.
        if (hours.signum() < 0 || hours.compareTo(MAX_REMAINING_HOURS) > 0
                || hours.stripTrailingZeros().scale() > 1 || hours.remainder(HALF_HOUR).signum() != 0) {
            throw new BusinessRuleException(
                    "remainingHours", "Remaining hours must be between 0 and 999.5, in steps of 0.5");
        }
    }

    /** Sets the position among the siblings; only {@link BacklogRanking} and the creation decide it. */
    void rankAt(int position) {
        if (position < 0) {
            throw new IllegalArgumentException("A rank is never negative");
        }
        this.rank = position;
    }

    /** Places a new item at the end of its group of {@code siblingCount} items. */
    public void placeLast(int siblingCount) {
        rankAt(siblingCount);
    }

    /** Whether this item is in the backlog of {@code other}. */
    public boolean belongsTo(Project other) {
        return Objects.equals(getProject().getId(), other.getId());
    }

    /** The parent's title, or {@code null} for an epic. */
    public String getParentTitle() {
        return parent == null ? null : parent.getTitle();
    }

    /** The parent's id, without loading the parent. */
    public Long parentId() {
        return parent == null ? null : parent.getId();
    }

    private static String normalizeTitle(String rawTitle) {
        String trimmed = Objects.requireNonNull(rawTitle, "title").trim();
        if (trimmed.length() < MIN_TITLE_LENGTH || trimmed.length() > MAX_TITLE_LENGTH) {
            throw new BusinessRuleException(
                    "title", "Title must be between " + MIN_TITLE_LENGTH + " and " + MAX_TITLE_LENGTH + " characters");
        }
        return trimmed;
    }

    private static Priority requirePriority(Priority priority) {
        if (priority == null) {
            throw new BusinessRuleException("priority", "Priority is required");
        }
        return priority;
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

    public Instant getDoneAt() {
        return doneAt;
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public WorkItemType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Priority getPriority() {
        return priority;
    }

    public WorkItemState getState() {
        return state;
    }

    public Integer getStoryPoints() {
        return storyPoints;
    }

    public String getAcceptanceCriteria() {
        return acceptanceCriteria;
    }

    public int getRank() {
        return rank;
    }

    public BigDecimal getRemainingHours() {
        return remainingHours;
    }

    public Long getSprintId() {
        return sprintId;
    }

    public AppUser getAssignee() {
        return assignee;
    }

    public AppUser getBackup() {
        return backup;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
