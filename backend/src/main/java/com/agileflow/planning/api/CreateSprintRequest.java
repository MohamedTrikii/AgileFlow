package com.agileflow.planning.api;

import com.agileflow.planning.domain.Sprint;
import com.agileflow.planning.domain.SprintDetails;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Body of POST /api/projects/{projectId}/releases/{releaseId}/sprints. Only these fields are writable. */
@Schema(name = "CreateSprintRequest")
public record CreateSprintRequest(
        @Schema(example = "Sprint 1")
        @NotBlank(message = "Name is required")
        @Size(min = Sprint.MIN_NAME_LENGTH, max = Sprint.MAX_NAME_LENGTH,
                message = "Name must be between 3 and 80 characters")
        String name,

        @Schema(example = "A team lead plans releases and sprints")
        @Size(max = Sprint.MAX_GOAL_LENGTH, message = "Goal must be at most 500 characters")
        String goal,

        @Schema(example = "2027-01-04") @NotNull(message = "Start date is required") LocalDate startDate,

        @Schema(example = "2027-01-15", description = "After the start date, at most 28 days in all")
        @NotNull(message = "End date is required")
        LocalDate endDate,

        @Schema(example = "30", description = "Story points the team can deliver: 1 to 999")
        @NotNull(message = "Capacity is required")
        @Min(value = Sprint.MIN_CAPACITY, message = "Capacity must be between 1 and 999 story points")
        @Max(value = Sprint.MAX_CAPACITY, message = "Capacity must be between 1 and 999 story points")
        Integer capacity) {

    public SprintDetails details() {
        return new SprintDetails(name, goal, startDate, endDate, capacity);
    }
}
