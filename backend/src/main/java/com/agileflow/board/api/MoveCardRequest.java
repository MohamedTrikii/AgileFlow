package com.agileflow.board.api;

import com.agileflow.backlog.domain.WorkItemState;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Body of POST /api/projects/{projectId}/board/items/{itemId}/forward and /back (US-21). Only this field is read.
 */
@Schema(name = "MoveCardRequest")
public record MoveCardRequest(
        @Schema(example = "IN_PROGRESS", description = "The state the card has on the caller's board; the move is refused if the item has moved since")
        @NotNull(message = "Say which column the card is moved from")
        WorkItemState from) {}
