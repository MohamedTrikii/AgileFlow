package com.agileflow.backlog.api;

import com.agileflow.backlog.domain.Priority;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemContent;
import com.agileflow.backlog.domain.WorkItemType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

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

        @Schema(example = "MUST") @NotNull(message = "Priority is required") Priority priority) {

    public WorkItemContent content() {
        return new WorkItemContent(title, description, priority);
    }
}
