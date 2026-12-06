package com.agileflow.planning.api;

import com.agileflow.planning.domain.Release;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

/** A release of a project's planning, with its sprints by start date (US-15). */
@Schema(name = "Release")
public record ReleaseResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Release 1") String name,
        @Schema(example = "2027-01-04") LocalDate startDate,
        @Schema(example = "2027-02-26") LocalDate endDate,
        @Schema(example = "8", description = "Length in whole weeks, rounded up") long weeks,
        List<SprintResponse> sprints) {

    /** A release with its sprints. */
    public static ReleaseResponse from(Release release, List<SprintResponse> sprints) {
        return new ReleaseResponse(release.getId(), release.getName(), release.getStartDate(),
                release.getEndDate(), release.lengthInWeeks(), List.copyOf(sprints));
    }

    /** A release that has no sprint yet: one just created. */
    public static ReleaseResponse from(Release release) {
        return from(release, List.of());
    }
}
