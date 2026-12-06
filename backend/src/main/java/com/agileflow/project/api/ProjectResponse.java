package com.agileflow.project.api;

import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;

@Schema(name = "Project")
public record ProjectResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "AgileFlow platform") String name,
        @Schema(example = "AGF") String key,
        String description,
        @Schema(example = "PLANNED") ProjectStatus status,
        @Schema(example = "2026-12-01") LocalDate startDate,
        @Schema(example = "2026-12-14") LocalDate endDate,
        @Schema(example = "1") Long teamId,
        @Schema(example = "Core Platform") String teamName,
        @Schema(example = "1", description = "The planning created with the project") Long planningId,
        @Schema(description = "Whether the caller may edit or delete it") boolean canManage,
        Instant createdAt,
        Instant updatedAt) {

    public static ProjectResponse from(Project project, boolean canManage) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getKey(),
                project.getDescription(),
                project.getStatus(),
                project.getStartDate(),
                project.getEndDate(),
                project.getTeam().getId(),
                project.getTeam().getName(),
                project.getPlanning().getId(),
                canManage,
                project.getCreatedAt(),
                project.getUpdatedAt());
    }
}
