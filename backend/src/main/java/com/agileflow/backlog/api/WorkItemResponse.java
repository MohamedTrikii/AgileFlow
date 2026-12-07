package com.agileflow.backlog.api;

import com.agileflow.backlog.domain.Priority;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemState;
import com.agileflow.backlog.domain.WorkItemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

@Schema(name = "WorkItem")
public record WorkItemResponse(
        @Schema(example = "12") Long id,
        @Schema(example = "EPIC") WorkItemType type,
        @Schema(description = "null for an epic") Long parentId,
        @Schema(example = "Sprint planning") String title,
        String description,
        @Schema(example = "MUST") Priority priority,
        @Schema(example = "NEW") WorkItemState state,
        @Schema(example = "5", description = "User stories only") Integer storyPoints,
        @Schema(description = "User stories only") String acceptanceCriteria,
        @Schema(example = "6", description = "Tasks only") BigDecimal remainingHours,
        @Schema(example = "0", description = "Position among the items with the same parent, from 0") int rank,
        @Schema(description = "Stories and tasks only; null when nobody is assigned (US-19)") PersonResponse assignee,
        @Schema(description = "Stories and tasks only; takes over from the assignee (US-19)") PersonResponse backup,
        Instant createdAt,
        Instant updatedAt,
        @Schema(description = "When the item reached Done (US-22); null before") Instant doneAt) {

    public static WorkItemResponse from(WorkItem item) {
        return new WorkItemResponse(
                item.getId(),
                item.getType(),
                item.parentId(),
                item.getTitle(),
                item.getDescription(),
                item.getPriority(),
                item.getState(),
                item.getStoryPoints(),
                item.getAcceptanceCriteria(),
                item.getRemainingHours(),
                item.getRank(),
                PersonResponse.from(item.getAssignee()),
                PersonResponse.from(item.getBackup()),
                item.getCreatedAt(),
                item.getUpdatedAt(),
                item.getDoneAt());
    }
}
