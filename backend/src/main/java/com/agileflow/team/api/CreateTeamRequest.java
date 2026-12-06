package com.agileflow.team.api;

import com.agileflow.team.domain.Team;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request payload to create a new team (US-03). */
public record CreateTeamRequest(
        @NotBlank(message = "Team name is required")
                @Size(max = Team.MAX_NAME_LENGTH, message = "Team name must be at most 100 characters")
                String name,
        Long projectManagerId) {}
