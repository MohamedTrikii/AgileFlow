package com.agileflow.backlog.api;

import com.agileflow.backlog.domain.Priority;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemContent;
import com.agileflow.backlog.domain.WorkItemType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Body of POST /api/projects/{projectId}/work-items. Only these fields are writable. */
@Schema(name = "CreateWorkItemRequest")
public record CreateWorkItemRequest(
        @Schema(example = "FEATURE") @NotNull(message = "Type is required") WorkItemType type,

        @Schema(example = "12", description = "Required for every type but EPIC (US-10)") Long parentId,

        @Schema(example = "Sprint planning")
        @NotBlank(message = "Title is required")
        @Size(min = WorkItem.MIN_TITLE_LENGTH, max = WorkItem.MAX_TITLE_LENGTH,
                message = "Title must be between 3 and 200 characters")
        String title,

        @Size(max = WorkItem.MAX_DESCRIPTION_LENGTH, message = "Description must be at most 4000 characters")
        String description,

        @Schema(example = "MUST") @NotNull(message = "Priority is required") Priority priority,

        @Schema(example = "5", description = "User stories only: 1, 2, 3, 5, 8 or 13") Integer storyPoints,

        @Schema(description = "User stories only")
        @Size(max = WorkItem.MAX_ACCEPTANCE_CRITERIA_LENGTH,
                message = "Acceptance criteria must be at most 4000 characters")
        String acceptanceCriteria,

        @Schema(example = "6", description = "Tasks only, required: 0 to 999.5 hours in steps of 0.5")
        BigDecimal remainingHours) {

    public WorkItemContent content() {
        return new WorkItemContent(title, description, priority, storyPoints, acceptanceCriteria, remainingHours);
    }
}
