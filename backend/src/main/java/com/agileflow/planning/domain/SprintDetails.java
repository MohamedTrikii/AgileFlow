package com.agileflow.planning.domain;

import java.time.LocalDate;

/** What the team lead writes about a sprint (US-15); checked by {@link Sprint}. */
public record SprintDetails(String name, String goal, LocalDate startDate, LocalDate endDate, Integer capacity) {}
