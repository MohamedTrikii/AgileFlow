package com.agileflow.project.api;

import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.project.domain.ProjectStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Body of POST and PUT /api/projects. Only these fields are writable. */
@Schema(name = "ProjectRequest")
public record ProjectRequest(
        @Schema(example = "AgileFlow platform")
        @NotBlank(message = "Name is required")
        @Size(min = Project.MIN_NAME_LENGTH, max = Project.MAX_NAME_LENGTH,
                message = "Name must be between 3 and 120 characters")
        String name,

        @Schema(example = "AGF", description = "2–10 letters or digits, starting with a letter; stored in upper case")
        @NotBlank(message = "Key is required")
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9]{1,9}$",
                message = "Key must be 2 to 10 letters or digits and start with a letter")
        String key,

        @Schema(example = "Agile project management application built by the team.")
        @Size(max = Project.MAX_DESCRIPTION_LENGTH, message = "Description must be at most 2000 characters")
        String description,

        @Schema(example = "PLANNED", description = "Defaults to PLANNED when omitted")
        ProjectStatus status,

        @Schema(example = "2026-12-01")
        LocalDate startDate,

        @Schema(example = "2026-12-14", description = "Must be on or after startDate")
        LocalDate endDate,

        @Schema(example = "1", description = "Owning team; set on creation, cannot change afterwards")
        @NotNull(message = "Team is required")
        Long teamId) {

    /** The editable fields, for the domain. */
    public ProjectDetails details() {
        return new ProjectDetails(name, key, description, status, startDate, endDate);
    }
}
