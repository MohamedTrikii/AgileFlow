package com.agileflow.planning.api;

import com.agileflow.planning.domain.Release;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** A release of a project's planning. */
@Schema(name = "Release")
public record ReleaseResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Release 1") String name,
        @Schema(example = "2027-01-04") LocalDate startDate,
        @Schema(example = "2027-02-26") LocalDate endDate,
        @Schema(example = "8", description = "Length in whole weeks, rounded up") long weeks) {

    public static ReleaseResponse from(Release release) {
        return new ReleaseResponse(release.getId(), release.getName(), release.getStartDate(),
                release.getEndDate(), release.lengthInWeeks());
    }
}
