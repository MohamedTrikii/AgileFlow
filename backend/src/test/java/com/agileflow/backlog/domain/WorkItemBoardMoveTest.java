package com.agileflow.backlog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.ConflictException;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** A story or a task of the active sprint moved one column on the board (US-21). */
class WorkItemBoardMoveTest {

    private static final Long SPRINT = 7L;
    private static final Long OTHER_SPRINT = 8L;

    private final Project project = new Project(new Team("Core"),
            new ProjectDetails("AgileFlow", "AGF", null, null, null, null));
    private final WorkItem epic = withId(new WorkItem(project, WorkItemType.EPIC, null, content()), 1L);
    private final WorkItem feature = withId(new WorkItem(project, WorkItemType.FEATURE, epic, content()), 2L);
    private final WorkItem story = withId(new WorkItem(project, WorkItemType.USER_STORY, feature,
            new WorkItemContent("Plan a sprint", null, Priority.MUST, 5, "Criteria", null)), 3L);

    private static WorkItemContent content() {
        return WorkItemContent.of("Item", null, Priority.MUST);
    }

    private static WorkItem withId(WorkItem item, long id) {
        ReflectionTestUtils.setField(item, "id", id);
        return item;
    }

    private WorkItem plannedStory() {
        story.markReady();
        story.planIn(SPRINT);
        return story;
    }

    private WorkItem plannedTask() {
        plannedStory();
        return new WorkItem(project, WorkItemType.TASK, story,
                new WorkItemContent("Task", null, Priority.MUST, null, null, BigDecimal.ONE));
    }

    private static void assertConflictOnState(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ConflictException.class,
                ex -> assertThat(ex.getFieldErrors()).extracting(e -> e.field()).containsExactly("state"));
    }

    @Test
    void theMovesGoOneColumnAtATime() {
        assertThat(BoardMove.FORWARD.target(WorkItemType.USER_STORY, WorkItemState.TO_DO))
                .contains(WorkItemState.IN_PROGRESS);
        assertThat(BoardMove.FORWARD.target(WorkItemType.USER_STORY, WorkItemState.IN_PROGRESS))
                .contains(WorkItemState.IN_REVIEW);
        assertThat(BoardMove.BACK.target(WorkItemType.USER_STORY, WorkItemState.IN_REVIEW))
                .contains(WorkItemState.IN_PROGRESS);
        assertThat(BoardMove.BACK.target(WorkItemType.TASK, WorkItemState.IN_PROGRESS)).contains(WorkItemState.TO_DO);
    }

    @Test
    void aTaskGoesOnToDoneButAStoryWaitsForTheProductOwner() {
        assertThat(BoardMove.FORWARD.target(WorkItemType.TASK, WorkItemState.IN_REVIEW)).contains(WorkItemState.DONE);
        assertThat(BoardMove.FORWARD.target(WorkItemType.USER_STORY, WorkItemState.IN_REVIEW)).isEmpty();
    }

    @Test
    void nothingMovesBackFromToDoNorOutOfDoneNorBeforeTheSprint() {
        assertThat(BoardMove.BACK.target(WorkItemType.USER_STORY, WorkItemState.TO_DO)).isEmpty();
        assertThat(BoardMove.BACK.target(WorkItemType.TASK, WorkItemState.DONE)).isEmpty();
        assertThat(BoardMove.FORWARD.target(WorkItemType.TASK, WorkItemState.DONE)).isEmpty();
        assertThat(BoardMove.FORWARD.target(WorkItemType.USER_STORY, WorkItemState.READY)).isEmpty();
        assertThat(BoardMove.FORWARD.target(WorkItemType.TASK, WorkItemState.NEW)).isEmpty();
    }

    @Test
    void aStoryOfTheActiveSprintMovesForwardAndBack() {
        WorkItem item = plannedStory();

        item.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT);
        item.move(BoardMove.FORWARD, WorkItemState.IN_PROGRESS, SPRINT);
        assertThat(item.getState()).isEqualTo(WorkItemState.IN_REVIEW);

        item.move(BoardMove.BACK, WorkItemState.IN_REVIEW, SPRINT);
        assertThat(item.getState()).isEqualTo(WorkItemState.IN_PROGRESS);
        assertThat(item.getSprintId()).isEqualTo(SPRINT);
    }

    @Test
    void aTaskIsDoneAtTheEndOfItsMoves() {
        WorkItem task = plannedTask();

        task.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT);
        task.move(BoardMove.FORWARD, WorkItemState.IN_PROGRESS, SPRINT);
        task.move(BoardMove.FORWARD, WorkItemState.IN_REVIEW, SPRINT);

        assertThat(task.isDone()).isTrue();
        assertConflictOnState(() -> task.move(BoardMove.BACK, WorkItemState.DONE, SPRINT));
    }

    @Test
    void aStoryInReviewIsRefusedAndTheMessageSaysWhoAcceptsIt() {
        WorkItem item = plannedStory();
        item.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT);
        item.move(BoardMove.FORWARD, WorkItemState.IN_PROGRESS, SPRINT);

        assertThatThrownBy(() -> item.move(BoardMove.FORWARD, WorkItemState.IN_REVIEW, SPRINT))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("the product owner accepts it");
        assertThat(item.getState()).isEqualTo(WorkItemState.IN_REVIEW);
    }

    @Test
    void aStaleBoardNeverMovesTheItem() {
        WorkItem item = plannedStory();
        item.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT);

        assertThatThrownBy(() -> item.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("it is now IN_PROGRESS");
        assertThat(item.getState()).isEqualTo(WorkItemState.IN_PROGRESS);
    }

    @Test
    void onlyAnItemOfTheActiveSprintMoves() {
        WorkItem item = plannedStory();

        assertConflictOnState(() -> item.move(BoardMove.FORWARD, WorkItemState.TO_DO, OTHER_SPRINT));
        assertConflictOnState(() -> item.move(BoardMove.FORWARD, WorkItemState.TO_DO, null));
        assertThat(item.getState()).isEqualTo(WorkItemState.TO_DO);
    }
}
