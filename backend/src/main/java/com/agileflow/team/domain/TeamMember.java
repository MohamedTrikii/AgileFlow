package com.agileflow.team.domain;

import com.agileflow.identity.domain.AppUser;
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
import java.util.Objects;

/** Membership linking a user to a team with a {@link ProjectRole}. */
@Entity
@Table(name = "team_member")
public class TeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(name = "project_role", nullable = false, length = 30)
    private ProjectRole projectRole;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TeamMember() {
        // for JPA
    }

    TeamMember(Team team, AppUser user, ProjectRole projectRole) {
        this.team = Objects.requireNonNull(team, "team");
        this.user = Objects.requireNonNull(user, "user");
        this.projectRole = Objects.requireNonNull(projectRole, "projectRole");
    }

    void changeRole(ProjectRole newRole) {
        this.projectRole = Objects.requireNonNull(newRole, "newRole");
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public ProjectRole getProjectRole() {
        return projectRole;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
