package com.agileflow.planning.api;

import com.agileflow.planning.domain.Release;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Body of POST /api/projects/{projectId}/releases. Only these fields are writable. */
@Schema(name = "CreateReleaseRequest")
public record CreateReleaseRequest(
        @Schema(example = "Release 1")
        @NotBlank(message = "Name is required")
        @Size(min = Release.MIN_NAME_LENGTH, max = Release.MAX_NAME_LENGTH,
                message = "Name must be between 3 and 80 characters")
        String name,

        @Schema(example = "2027-01-04") @NotNull(message = "Start date is required") LocalDate startDate,

        @Schema(example = "2027-02-26", description = "Strictly after the start date")
        @NotNull(message = "End date is required")
        LocalDate endDate) {}
