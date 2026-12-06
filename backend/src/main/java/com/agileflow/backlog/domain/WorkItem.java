package com.agileflow.backlog.domain;

import com.agileflow.common.error.BusinessRuleException;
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
import java.time.Instant;
import java.util.Objects;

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
        this.parent = parent;
        apply(content);
    }

    /** Replaces the title, description and priority; type and parent never change. */
    public void edit(WorkItemContent content) {
        apply(content);
    }

    private void apply(WorkItemContent content) {
        Objects.requireNonNull(content, "content");
        this.title = normalizeTitle(content.title());
        this.description = blankToNull(content.description());
        this.priority = requirePriority(content.priority());
    }

    /** Whether this item is in the backlog of {@code other}. */
    public boolean belongsTo(Project other) {
        return Objects.equals(getProject().getId(), other.getId());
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
