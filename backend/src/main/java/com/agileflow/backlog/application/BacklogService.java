package com.agileflow.backlog.application;

import com.agileflow.backlog.api.BacklogResponse;
import com.agileflow.backlog.api.CreateWorkItemRequest;
import com.agileflow.backlog.api.UpdateWorkItemRequest;
import com.agileflow.backlog.api.WorkItemResponse;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.infrastructure.WorkItemRepository;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Project;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Backlog use cases: read a project's backlog, create and edit its items (US-07). */
@Service
public class BacklogService {

    private static final Logger log = LoggerFactory.getLogger(BacklogService.class);

    private final WorkItemRepository workItems;
    private final ProjectService projectService;

    public BacklogService(WorkItemRepository workItems, ProjectService projectService) {
        this.workItems = workItems;
        this.projectService = projectService;
    }

    /** Every item of the project's backlog, with whether the actor may edit them. */
    @Transactional(readOnly = true)
    public BacklogResponse backlog(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        return new BacklogResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                canEdit(project, actor),
                workItems.findByProjectIdOrderByIdAsc(projectId).stream().map(WorkItemResponse::from).toList());
    }

    /** One item of the project's backlog. */
    @Transactional(readOnly = true)
    public WorkItemResponse get(Long projectId, Long id, AuthenticatedUser actor) {
        projectService.requireVisibleProject(projectId, actor);
        return WorkItemResponse.from(findInProject(projectId, id));
    }

    /** Creates an item under its parent; the hierarchy rules of US-10 apply. */
    @Transactional
    public WorkItemResponse create(Long projectId, CreateWorkItemRequest request, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        WorkItem parent = request.parentId() == null ? null : findParent(request.parentId());
        WorkItem saved = workItems.saveAndFlush(new WorkItem(project, request.type(), parent, request.content()));
        log.info("Work item created: id={} type={} projectId={} by userId={}",
                saved.getId(), saved.getType(), projectId, actor.userId());
        return WorkItemResponse.from(saved);
    }

    /** Edits an item's title, description and priority. */
    @Transactional
    public WorkItemResponse edit(Long projectId, Long id, UpdateWorkItemRequest request, AuthenticatedUser actor) {
        projectService.requireVisibleProject(projectId, actor);
        WorkItem item = findInProject(projectId, id);
        item.edit(request.content());
        return WorkItemResponse.from(workItems.saveAndFlush(item));
    }

    private WorkItem findInProject(Long projectId, Long id) {
        return workItems.findByIdAndProjectId(id, projectId)
                .orElseThrow(() -> new NotFoundException("Work item " + id + " not found in this project"));
    }

    /** An unknown parent is a 404; a parent from another project is refused by the WorkItem itself. */
    private WorkItem findParent(Long parentId) {
        return workItems.findById(parentId)
                .orElseThrow(() -> new NotFoundException("Parent work item " + parentId + " not found"));
    }

    private static boolean canEdit(Project project, AuthenticatedUser actor) {
        return actor.admin() || project.hasProductOwner(actor.userId());
    }
}
