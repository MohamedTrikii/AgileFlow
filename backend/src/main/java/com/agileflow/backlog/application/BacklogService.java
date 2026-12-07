package com.agileflow.backlog.application;

import com.agileflow.backlog.api.AssignWorkItemRequest;
import com.agileflow.backlog.api.BacklogResponse;
import com.agileflow.backlog.api.CreateWorkItemRequest;
import com.agileflow.backlog.api.PersonResponse;
import com.agileflow.backlog.api.SprintItemResponse;
import com.agileflow.backlog.api.SprintOutcomeResponse;
import com.agileflow.backlog.api.UpdateWorkItemRequest;
import com.agileflow.backlog.api.WorkItemResponse;
import com.agileflow.backlog.domain.BacklogRanking;
import com.agileflow.backlog.domain.BoardMove;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemState;
import com.agileflow.backlog.domain.WorkItemType;
import com.agileflow.backlog.infrastructure.SprintLoad;
import com.agileflow.backlog.infrastructure.WorkItemRepository;
import com.agileflow.common.error.ForbiddenException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.common.security.AuthenticatedUser;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.Project;
import com.agileflow.team.domain.TeamMember;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backlog use cases (US-07): the members of a project's team read its backlog; an administrator or the
 * team's product owner creates and edits its epics, features and user stories; any member of the team
 * creates and edits its tasks (US-09).
 */
@Service
public class BacklogService {

    private static final Logger log = LoggerFactory.getLogger(BacklogService.class);
    private static final String NOT_THE_PRODUCT_OWNER = "Only an administrator or the product owner of this "
            + "project's team can change its epics, features and user stories";
    private static final String NOT_THE_TEAM_LEAD =
            "Only an administrator or the team lead of this project's team assigns its stories and tasks";

    private final WorkItemRepository workItems;
    private final ProjectService projectService;

    public BacklogService(WorkItemRepository workItems, ProjectService projectService) {
        this.workItems = workItems;
        this.projectService = projectService;
    }

    /**
     * Every item of the project's backlog, with what the actor may edit. Whoever gets this far sees the
     * project, so is an administrator or a member of its team: they may edit tasks.
     */
    @Transactional(readOnly = true)
    public BacklogResponse backlog(Long projectId, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        return new BacklogResponse(
                project.getId(),
                project.getKey(),
                project.getName(),
                isProductOwnerOrAdmin(project, actor),
                true,
                isTeamLeadOrAdmin(project, actor),
                activeMembers(project),
                workItems.findByProjectIdOrderByRankAscIdAsc(projectId).stream().map(WorkItemResponse::from).toList());
    }

    /**
     * Gives a story or a task its assignee and backup, replacing the previous pair (US-19). Who may do it is
     * checked before the item and the users are looked up.
     */
    @Transactional
    public WorkItemResponse assign(Long projectId, Long id, AssignWorkItemRequest request, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        if (!isTeamLeadOrAdmin(project, actor)) {
            throw new ForbiddenException(NOT_THE_TEAM_LEAD);
        }
        WorkItem item = findInProject(projectId, id);
        item.assign(request.assigneeId(), request.backupId());
        WorkItem saved = workItems.saveAndFlush(item);
        log.info("Work item assigned: id={} assigneeId={} backupId={} projectId={} by userId={}",
                id, request.assigneeId(), request.backupId(), projectId, actor.userId());
        return WorkItemResponse.from(saved);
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
        ensureCanEdit(project, request.type(), actor);
        WorkItem parent = request.parentId() == null ? null : findParent(request.parentId());
        WorkItem item = new WorkItem(project, request.type(), parent, request.content());
        item.placeLast(lockSiblings(projectId, item.parentId()).size());
        WorkItem saved = workItems.saveAndFlush(item);
        log.info("Work item created: id={} type={} projectId={} by userId={}",
                saved.getId(), saved.getType(), projectId, actor.userId());
        return WorkItemResponse.from(saved);
    }

    /** Edits an item's content; who may do so depends on its type. */
    @Transactional
    public WorkItemResponse edit(Long projectId, Long id, UpdateWorkItemRequest request, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        WorkItem item = findInProject(projectId, id);
        ensureCanEdit(project, item.getType(), actor);
        item.edit(request.content());
        return WorkItemResponse.from(workItems.saveAndFlush(item));
    }

    /**
     * Moves an item among its siblings (US-11) and answers the group in its new order. Who may move it is who
     * may edit its type.
     */
    @Transactional
    public List<WorkItemResponse> move(Long projectId, Long id, int rank, AuthenticatedUser actor) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        WorkItem item = findInProject(projectId, id);
        ensureCanEdit(project, item.getType(), actor);
        List<WorkItem> group = BacklogRanking.move(lockSiblings(projectId, item.parentId()), item, rank);
        workItems.flush();
        log.info("Work item moved: id={} rank={} projectId={} by userId={}", id, rank, projectId, actor.userId());
        return group.stream().map(WorkItemResponse::from).toList();
    }

    /** New → Ready for a user story that meets the Definition of Ready (US-13); the product owner decides. */
    @Transactional
    public WorkItemResponse markReady(Long projectId, Long id, AuthenticatedUser actor) {
        return changeState(projectId, id, actor, WorkItem::markReady);
    }

    /** Ready → New: the story needs more work before it can be planned (US-13); the product owner decides. */
    @Transactional
    public WorkItemResponse backToNew(Long projectId, Long id, AuthenticatedUser actor) {
        return changeState(projectId, id, actor, WorkItem::backToNew);
    }

    private WorkItemResponse changeState(
            Long projectId, Long id, AuthenticatedUser actor, Consumer<WorkItem> transition) {
        Project project = projectService.requireVisibleProject(projectId, actor);
        WorkItem item = findInProject(projectId, id);
        if (!isProductOwnerOrAdmin(project, actor)) {
            throw new ForbiddenException(
                    "Only an administrator or the product owner of this project's team decides when a story is Ready");
        }
        WorkItemState from = item.getState();
        transition.accept(item);
        WorkItem saved = workItems.saveAndFlush(item);
        log.info("Work item state: id={} {} -> {} projectId={} by userId={}",
                id, from, saved.getState(), projectId, actor.userId());
        return WorkItemResponse.from(saved);
    }

    // --- For the planning (US-16): the caller has already checked who may, and locked the planning. ---

    /** Plans a Ready story of the project in {@code sprintId}; its tasks follow it. */
    @Transactional
    public void planInSprint(Long projectId, Long itemId, Long sprintId) {
        WorkItem story = findInProject(projectId, itemId);
        story.planIn(sprintId);
        moveTasksWith(story);
        log.info("Work item planned: id={} sprintId={} projectId={}", itemId, sprintId, projectId);
    }

    /** Takes a story of {@code sprintId} back to Ready in the backlog; its tasks follow it. */
    @Transactional
    public void unplanFromSprint(Long projectId, Long itemId, Long sprintId) {
        WorkItem story = findInProject(projectId, itemId);
        story.unplanFrom(sprintId);
        moveTasksWith(story);
        log.info("Work item unplanned: id={} sprintId={} projectId={}", itemId, sprintId, projectId);
    }

    /**
     * Sends the unfinished items of a closing sprint back to the backlog (US-18) and counts its outcome on the
     * stories, before they move. Done items stay in the sprint. The caller found the sprint in this project, and
     * only this project's items are ever planned in it.
     */
    @Transactional
    public SprintOutcomeResponse returnUnfinished(Long projectId, Long sprintId) {
        List<WorkItem> items = workItems.findBySprintId(sprintId);
        List<WorkItem> stories = items.stream().filter(item -> item.getType() == WorkItemType.USER_STORY).toList();
        SprintOutcomeResponse outcome = new SprintOutcomeResponse(
                (int) stories.stream().filter(WorkItem::isDone).count(),
                points(stories.stream().filter(WorkItem::isDone).toList()),
                (int) stories.stream().filter(story -> !story.isDone()).count(),
                points(stories.stream().filter(story -> !story.isDone()).toList()));
        items.stream().filter(item -> !item.isDone()).forEach(WorkItem::returnToBacklog);
        workItems.flush();
        log.info("Sprint items returned: sprintId={} projectId={} returnedStories={}",
                sprintId, projectId, outcome.returnedStories());
        return outcome;
    }

    private static int points(List<WorkItem> stories) {
        return stories.stream().map(WorkItem::getStoryPoints).filter(Objects::nonNull).mapToInt(Integer::intValue).sum();
    }

    /** The user stories of a sprint, then the project's Ready stories, each in backlog order. */
    @Transactional(readOnly = true)
    public SprintStories sprintStories(Long projectId, Long sprintId) {
        List<WorkItem> stories = BacklogRanking.inBacklogOrder(workItems.findByProjectIdOrderByRankAscIdAsc(projectId))
                .stream()
                .filter(item -> item.getType() == WorkItemType.USER_STORY)
                .toList();
        return new SprintStories(
                stories.stream().filter(story -> story.isIn(sprintId)).map(WorkItemResponse::from).toList(),
                stories.stream().filter(story -> story.getState() == WorkItemState.READY)
                        .map(WorkItemResponse::from).toList());
    }

    /**
     * The stories and tasks of a sprint as board cards (US-20), in backlog order so each task follows its story;
     * each card says whether the actor may move it (US-21), how many of a story's tasks are open and whether the
     * actor may accept it (US-22). For the board: the caller has checked that the actor sees the project.
     */
    @Transactional(readOnly = true)
    public List<SprintItemResponse> sprintItems(Project project, Long sprintId, AuthenticatedUser actor) {
        List<WorkItem> items = BacklogRanking.inBacklogOrder(workItems.findByProjectIdOrderByRankAscIdAsc(project.getId()))
                .stream().filter(item -> item.isIn(sprintId)).toList();
        Map<Long, Long> openTasks = items.stream()
                .filter(item -> item.getType() == WorkItemType.TASK && !item.isDone())
                .collect(Collectors.groupingBy(WorkItem::parentId, Collectors.counting()));
        boolean productOwner = isProductOwnerOrAdmin(project, actor);
        return items.stream()
                .map(item -> {
                    long open = item.getType() == WorkItemType.USER_STORY ? openTasks.getOrDefault(item.getId(), 0L) : 0L;
                    return new SprintItemResponse(
                            WorkItemResponse.from(item),
                            item.getType() == WorkItemType.TASK ? item.getParentTitle() : null,
                            item.isWorkedOnBy(actor.userId()),
                            open,
                            productOwner && item.getType() == WorkItemType.USER_STORY
                                    && item.getState() == WorkItemState.IN_REVIEW && open == 0);
                })
                .toList();
    }

    /**
     * Moves a story or a task of the active sprint one column (US-21) for its assignee or its backup. The item is
     * read under a row lock, then who may move it is checked before its state. For the board: the caller has
     * checked that the actor sees the project.
     */
    @Transactional
    public void moveOnBoard(Long projectId, Long itemId, BoardMove move, WorkItemState from, Long activeSprint,
            Long userId) {
        WorkItem item = workItems.lockByIdAndProjectId(itemId, projectId)
                .orElseThrow(() -> new NotFoundException("Work item " + itemId + " not found in this project"));
        if (!item.isWorkedOnBy(userId)) {
            throw new ForbiddenException("Only the assignee or the backup of this item moves it on the board");
        }
        item.move(move, from, activeSprint);
        workItems.saveAndFlush(item);
        log.info("Board move: id={} {} {} -> {} projectId={} by userId={}",
                itemId, move.label(), from, item.getState(), projectId, userId);
    }

    /**
     * The product owner, or an administrator, accepts a story of the active sprint in review once its tasks are all
     * Done (US-22). The story is read under a row lock; who may accept is checked before its state. For the board:
     * the caller has checked that the actor sees the project.
     */
    @Transactional
    public void acceptStory(Project project, Long itemId, Long activeSprint, AuthenticatedUser actor) {
        WorkItem story = workItems.lockByIdAndProjectId(itemId, project.getId())
                .orElseThrow(() -> new NotFoundException("Work item " + itemId + " not found in this project"));
        if (!isProductOwnerOrAdmin(project, actor)) {
            throw new ForbiddenException("Only an administrator or the product owner of this project's team accepts a story");
        }
        story.accept(workItems.countByParentIdAndStateNot(itemId, WorkItemState.DONE), activeSprint);
        workItems.saveAndFlush(story);
        log.info("Story accepted: id={} projectId={} by userId={}", itemId, project.getId(), actor.userId());
    }

    /** The stories and tasks of a sprint of the project (US-23). For other features: the caller checked access. */
    @Transactional(readOnly = true)
    public List<WorkItemResponse> sprintWork(Long projectId, Long sprintId) {
        return workItems.findBySprintId(sprintId).stream()
                .filter(item -> item.getProject().getId().equals(projectId))
                .map(WorkItemResponse::from)
                .toList();
    }

    /** The story points planned in each sprint of the project; a sprint without items is absent. */
    @Transactional(readOnly = true)
    public Map<Long, Integer> loadBySprint(Long projectId) {
        return workItems.loadBySprint(projectId).stream()
                .collect(Collectors.toMap(SprintLoad::getSprintId, load -> load.getPoints().intValue()));
    }

    /** The stories of a sprint and the Ready stories that may join them, in backlog order. */
    public record SprintStories(List<WorkItemResponse> planned, List<WorkItemResponse> candidates) {

        /** The sum of the planned stories' points. */
        public int load() {
            return planned.stream().map(WorkItemResponse::storyPoints).filter(Objects::nonNull)
                    .mapToInt(Integer::intValue).sum();
        }
    }

    private void moveTasksWith(WorkItem story) {
        workItems.findByParentIdOrderByRankAscIdAsc(story.getId()).forEach(WorkItem::followStory);
        workItems.flush();
    }

    /** The group of items under {@code parentId} (the project's epics when null), locked for this transaction. */
    private List<WorkItem> lockSiblings(Long projectId, Long parentId) {
        return parentId == null ? workItems.lockRootItems(projectId) : workItems.lockChildren(parentId);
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

    /**
     * The actor already sees the project (an administrator or a team member), which is enough for a task;
     * any other type needs an administrator or the team's product owner.
     */
    private static void ensureCanEdit(Project project, WorkItemType type, AuthenticatedUser actor) {
        if (type.isOwnedByProductOwner() && !isProductOwnerOrAdmin(project, actor)) {
            throw new ForbiddenException(NOT_THE_PRODUCT_OWNER);
        }
    }

    private static boolean isProductOwnerOrAdmin(Project project, AuthenticatedUser actor) {
        return actor.admin() || project.hasProductOwner(actor.userId());
    }

    private static boolean isTeamLeadOrAdmin(Project project, AuthenticatedUser actor) {
        return actor.admin() || project.hasTeamLead(actor.userId());
    }

    /** Who may be given work: the team's active members, by name. */
    private static List<PersonResponse> activeMembers(Project project) {
        return project.getTeam().getMembers().stream()
                .map(TeamMember::getUser)
                .filter(AppUser::isActive)
                .sorted(Comparator.comparing(AppUser::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(PersonResponse::from)
                .toList();
    }
}
