package com.agileflow.team.api;

import com.agileflow.team.domain.ProjectRole;
import jakarta.validation.constraints.NotNull;

/** Request payload to change a team member's project role (US-04). */
public record ChangeMemberRoleRequest(
        @NotNull(message = "Project role is required") ProjectRole projectRole) {}
