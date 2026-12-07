package com.agileflow.planning.api;

import com.agileflow.planning.domain.Sprint;
import com.agileflow.planning.domain.SprintState;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** A sprint of a release. */
@Schema(name = "Sprint")
public record SprintResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "1") Long releaseId,
        @Schema(example = "Sprint 1") String name,
        @Schema(example = "A team lead plans releases and sprints") String goal,
        @Schema(example = "2027-01-04") LocalDate startDate,
        @Schema(example = "2027-01-15") LocalDate endDate,
        @Schema(example = "30", description = "In story points") int capacity,
        @Schema(example = "PLANNED") SprintState state,
        @Schema(example = "21", description = "Story points of its user stories (US-16)") int load) {

    /** The sprint with {@code load} story points planned in it. */
    public static SprintResponse from(Sprint sprint, int load) {
        return new SprintResponse(sprint.getId(), sprint.getRelease().getId(), sprint.getName(), sprint.getGoal(),
                sprint.getStartDate(), sprint.getEndDate(), sprint.getCapacity(), sprint.getState(), load);
    }
}
