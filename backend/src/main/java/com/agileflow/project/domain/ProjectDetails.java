package com.agileflow.project.domain;

import java.time.LocalDate;

/** The editable fields of a project, as given by the user (normalised and checked by {@link Project}). */
public record ProjectDetails(
        String name,
        String key,
        String description,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate endDate) {}
