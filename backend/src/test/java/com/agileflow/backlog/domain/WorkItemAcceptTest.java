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

/** The product owner accepts a story in review, and a Done item never changes again (US-22). */
class WorkItemAcceptTest {

    private static final Long SPRINT = 7L;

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

    private static WorkItemContent taskContent() {
        return new WorkItemContent("Task", null, Priority.MUST, null, null, BigDecimal.ONE);
    }

    private WorkItem storyInReview() {
        story.markReady();
        story.planIn(SPRINT);
        story.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT);
        story.move(BoardMove.FORWARD, WorkItemState.IN_PROGRESS, SPRINT);
        return story;
    }

    private static void assertConflictOnState(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ConflictException.class,
                ex -> assertThat(ex.getFieldErrors()).extracting(e -> e.field()).containsExactly("state"));
    }

    @Test
    void aStoryInReviewWithoutOpenTasksIsAcceptedAndDated() {
        WorkItem accepted = storyInReview();

        accepted.accept(0, SPRINT);

        assertThat(accepted.isDone()).isTrue();
        assertThat(accepted.getDoneAt()).isNotNull();
        assertThat(accepted.getSprintId()).isEqualTo(SPRINT);
    }

    @Test
    void openTasksKeepItInReviewAndAreCounted() {
        WorkItem inReview = storyInReview();

        assertThatThrownBy(() -> inReview.accept(1, SPRINT)).hasMessage("1 task is not Done yet");
        assertThatThrownBy(() -> inReview.accept(3, SPRINT)).hasMessage("3 tasks are not Done yet");
        assertThat(inReview.getState()).isEqualTo(WorkItemState.IN_REVIEW);
        assertThat(inReview.getDoneAt()).isNull();
    }

    @Test
    void onlyAStoryInReviewOfTheActiveSprintIsAccepted() {
        story.markReady();
        story.planIn(SPRINT);
        assertConflictOnState(() -> story.accept(0, SPRINT));

        WorkItem task = new WorkItem(project, WorkItemType.TASK, story, taskContent());
        assertConflictOnState(() -> task.accept(0, SPRINT));

        story.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT);
        story.move(BoardMove.FORWARD, WorkItemState.IN_PROGRESS, SPRINT);
        assertConflictOnState(() -> story.accept(0, 8L));
        assertConflictOnState(() -> story.accept(0, null));
        story.accept(0, SPRINT);
        assertConflictOnState(() -> story.accept(0, SPRINT));
    }

    @Test
    void aTaskFinishedOnTheBoardIsDated() {
        storyInReview();
        WorkItem task = new WorkItem(project, WorkItemType.TASK, story, taskContent());
        task.move(BoardMove.FORWARD, WorkItemState.TO_DO, SPRINT);
        task.move(BoardMove.FORWARD, WorkItemState.IN_PROGRESS, SPRINT);
        assertThat(task.getDoneAt()).isNull();

        task.move(BoardMove.FORWARD, WorkItemState.IN_REVIEW, SPRINT);

        assertThat(task.getDoneAt()).isNotNull();
    }

    @Test
    void aDoneItemIsNeverEditedAssignedNorGivenATask() {
        storyInReview().accept(0, SPRINT);

        assertConflictOnState(() -> story.edit(
                new WorkItemContent("Renamed", null, Priority.MUST, 5, "Criteria", null)));
        assertConflictOnState(() -> story.assign(null, null));
        assertConflictOnState(() -> new WorkItem(project, WorkItemType.TASK, story, taskContent()));
        assertThat(story.getTitle()).isEqualTo("Plan a sprint");
    }
}
