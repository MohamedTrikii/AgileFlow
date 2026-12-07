package com.agileflow.team.domain;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.identity.domain.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Agile team aggregate (US-03, US-04).
 *
 * <p>Owns the membership invariants: a user can belong to a team at most once, and each team has
 * at most one {@code PROJECT_MANAGER}, one {@code PRODUCT_OWNER}, and one {@code TEAM_LEAD}.
 */
@Entity
@Table(name = "team")
public class Team {

    public static final int MAX_NAME_LENGTH = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = MAX_NAME_LENGTH)
    private String name;

    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<TeamMember> members = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Team() {
        // for JPA
    }

    public Team(String name) {
        this.name = normalizeName(name);
    }

    public static String normalizeName(String rawName) {
        String trimmed = Objects.requireNonNull(rawName, "name").trim();
        if (trimmed.isEmpty()) {
            throw new BusinessRuleException("name", "Team name is required");
        }
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new BusinessRuleException("name", "Team name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        return trimmed;
    }

    /** Adds a user with a project role, enforcing uniqueness per user and per leadership role. */
    public TeamMember addMember(AppUser user, ProjectRole role) {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(role, "role");
        if (!user.isActive()) {
            throw new BusinessRuleException("userId", "Deactivated users cannot be added to a team");
        }
        if (containsUser(user)) {
            throw new ConflictException("userId", "User is already a member of this team");
        }
        ensureSingletonRoleAvailable(role, null);

        TeamMember member = new TeamMember(this, user, role);
        members.add(member);
        return member;
    }

    /** Changes an existing member's project role while preserving singleton role uniqueness. */
    public TeamMember changeMemberRole(Long userId, ProjectRole newRole) {
        Objects.requireNonNull(newRole, "newRole");
        TeamMember member = findMemberByUserId(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " is not a member of team " + id));
        if (member.getProjectRole() == newRole) {
            return member;
        }
        ensureSingletonRoleAvailable(newRole, userId);
        member.changeRole(newRole);
        return member;
    }

    /** Removes a member from the team. */
    public void removeMember(Long userId) {
        TeamMember member = findMemberByUserId(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " is not a member of team " + id));
        members.remove(member);
    }

    public Optional<AppUser> projectManager() {
        return holderOf(ProjectRole.PROJECT_MANAGER);
    }

    public Optional<AppUser> productOwner() {
        return holderOf(ProjectRole.PRODUCT_OWNER);
    }

    public Optional<AppUser> teamLead() {
        return holderOf(ProjectRole.TEAM_LEAD);
    }

    public boolean has(AppUser user, ProjectRole role) {
        if (user == null || role == null) {
            return false;
        }
        return members.stream()
                .anyMatch(m -> sameUser(m.getUser(), user) && m.getProjectRole() == role);
    }

    /** Whether the user belongs to this team, whatever their project role. */
    public boolean isMember(Long userId) {
        return userId != null && findMemberByUserId(userId).isPresent();
    }

    public boolean isProjectManager(Long userId) {
        return holds(userId, ProjectRole.PROJECT_MANAGER);
    }

    /** Whether the user is a member of this team with {@code role}. */
    public boolean holds(Long userId, ProjectRole role) {
        if (userId == null || role == null) {
            return false;
        }
        return members.stream()
                .anyMatch(m -> Objects.equals(m.getUser().getId(), userId) && m.getProjectRole() == role);
    }

    public Optional<TeamMember> findMemberByUserId(Long userId) {
        return members.stream()
                .filter(m -> Objects.equals(m.getUser().getId(), userId))
                .findFirst();
    }

    public List<ProjectRole> missingRequiredRoles() {
        return Arrays.stream(ProjectRole.values())
                .filter(ProjectRole::isUniquePerTeam)
                .filter(role -> holderOf(role).isEmpty())
                .toList();
    }

    public boolean hasCompleteLeadership() {
        return missingRequiredRoles().isEmpty();
    }

    private Optional<AppUser> holderOf(ProjectRole role) {
        return members.stream()
                .filter(m -> m.getProjectRole() == role)
                .map(TeamMember::getUser)
                .findFirst();
    }

    private void ensureSingletonRoleAvailable(ProjectRole role, Long ignoredUserId) {
        if (!role.isUniquePerTeam()) {
            return;
        }
        boolean occupied = members.stream()
                .anyMatch(m -> m.getProjectRole() == role
                        && (ignoredUserId == null || !Objects.equals(m.getUser().getId(), ignoredUserId)));
        if (occupied) {
            throw new ConflictException("projectRole", "This team already has a " + role.label());
        }
    }

    private boolean containsUser(AppUser user) {
        return members.stream().anyMatch(m -> sameUser(m.getUser(), user));
    }

    private static boolean sameUser(AppUser a, AppUser b) {
        if (a.getId() != null && b.getId() != null) {
            return Objects.equals(a.getId(), b.getId());
        }
        return a == b || Objects.equals(a.getEmail(), b.getEmail());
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

    public List<TeamMember> getMembers() {
        return List.copyOf(members);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
