package com.agileflow.planning.api;

import com.agileflow.backlog.api.SprintOutcomeResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/** The answer to closing a sprint (US-18): its outcome, and its plan now that it is closed. */
@Schema(name = "SprintClose")
public record SprintCloseResponse(SprintOutcomeResponse summary, SprintPlanResponse plan) {}
