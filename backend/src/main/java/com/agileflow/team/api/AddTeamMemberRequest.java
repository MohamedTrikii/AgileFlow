package com.agileflow.team.api;

import com.agileflow.team.domain.ProjectRole;
import jakarta.validation.constraints.NotNull;

/** Request payload to add a member with a project role to a team (US-04). */
public record AddTeamMemberRequest(
        @NotNull(message = "User is required") Long userId,
        @NotNull(message = "Project role is required") ProjectRole projectRole) {}
