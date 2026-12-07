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

/** A story planned in a sprint and taken out of it, its tasks following it (US-16). */
class WorkItemPlanningTest {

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

    private WorkItem task() {
        return new WorkItem(project, WorkItemType.TASK, story,
                new WorkItemContent("Task", null, Priority.MUST, null, null, BigDecimal.ONE));
    }

    private static void assertConflictOnState(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ConflictException.class,
                ex -> assertThat(ex.getFieldErrors()).extracting(e -> e.field()).containsExactly("state"));
    }

    @Test
    void aReadyStoryIsPlannedToDoInTheSprint() {
        story.markReady();

        story.planIn(SPRINT);

        assertThat(story.getState()).isEqualTo(WorkItemState.TO_DO);
        assertThat(story.getSprintId()).isEqualTo(SPRINT);
        assertThat(story.isIn(SPRINT)).isTrue();
        assertThat(story.isIn(OTHER_SPRINT)).isFalse();
    }

    @Test
    void itsTasksFollowItIntoTheSprintAndBack() {
        WorkItem task = task();
        story.markReady();

        story.planIn(SPRINT);
        task.followStory();
        assertThat(task.getState()).isEqualTo(WorkItemState.TO_DO);
        assertThat(task.getSprintId()).isEqualTo(SPRINT);

        story.unplanFrom(SPRINT);
        task.followStory();
        assertThat(story.getState()).isEqualTo(WorkItemState.READY);
        assertThat(story.getSprintId()).isNull();
        assertThat(task.getState()).isEqualTo(WorkItemState.NEW);
        assertThat(task.getSprintId()).isNull();
    }

    @Test
    void aTaskAddedToAPlannedStoryJoinsItsSprint() {
        story.markReady();
        story.planIn(SPRINT);

        WorkItem task = task();

        assertThat(task.getState()).isEqualTo(WorkItemState.TO_DO);
        assertThat(task.getSprintId()).isEqualTo(SPRINT);
    }

    @Test
    void aTaskOfAStoryInTheBacklogStaysNew() {
        assertThat(task().getState()).isEqualTo(WorkItemState.NEW);
        assertThat(task().getSprintId()).isNull();
    }

    @Test
    void onlyAReadyStoryIsPlanned() {
        assertConflictOnState(() -> story.planIn(SPRINT));
        story.markReady();
        story.planIn(SPRINT);
        assertConflictOnState(() -> story.planIn(OTHER_SPRINT));
        assertThat(story.getSprintId()).isEqualTo(SPRINT);
    }

    @Test
    void epicsFeaturesAndTasksAreNotPlannedOnTheirOwn() {
        assertConflictOnState(() -> epic.planIn(SPRINT));
        assertConflictOnState(() -> feature.planIn(SPRINT));
        assertConflictOnState(() -> task().planIn(SPRINT));
    }

    @Test
    void onlyAStoryOfThisSprintIsTakenOut() {
        assertConflictOnState(() -> story.unplanFrom(SPRINT));
        story.markReady();
        story.planIn(SPRINT);

        assertConflictOnState(() -> story.unplanFrom(OTHER_SPRINT));
        assertThat(story.isIn(SPRINT)).isTrue();
    }

    @Test
    void onlyATaskFollowsAStory() {
        assertThatThrownBy(story::followStory).isInstanceOf(IllegalStateException.class);
    }

    // --- US-18: back to the backlog ---

    @Test
    void anUnfinishedStoryGoesBackToReadyAndItsTaskToNew() {
        WorkItem task = task();
        story.markReady();
        story.planIn(SPRINT);
        task.followStory();
        ReflectionTestUtils.setField(story, "state", WorkItemState.IN_REVIEW);
        ReflectionTestUtils.setField(task, "state", WorkItemState.IN_PROGRESS);

        story.returnToBacklog();
        task.returnToBacklog();

        assertThat(story.getState()).isEqualTo(WorkItemState.READY);
        assertThat(story.getSprintId()).isNull();
        assertThat(task.getState()).isEqualTo(WorkItemState.NEW);
        assertThat(task.getSprintId()).isNull();
    }

    @Test
    void aDoneItemOrAnItemOutsideASprintIsNeverSentBack() {
        assertThatThrownBy(story::returnToBacklog).isInstanceOf(IllegalStateException.class);
        story.markReady();
        story.planIn(SPRINT);
        ReflectionTestUtils.setField(story, "state", WorkItemState.DONE);

        assertThat(story.isDone()).isTrue();
        assertThatThrownBy(story::returnToBacklog).isInstanceOf(IllegalStateException.class);
        assertThat(story.getSprintId()).isEqualTo(SPRINT);
    }
}
