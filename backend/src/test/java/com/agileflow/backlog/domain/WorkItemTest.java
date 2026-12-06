package com.agileflow.backlog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Rules of a backlog item: hierarchy and project (US-07, US-10), content limits, story fields (US-08), tasks (US-09). */
class WorkItemTest {

    private static final WorkItemContent CONTENT = WorkItemContent.of("  Sprint planning  ", "  ", Priority.MUST);

    private final Project project = project(1, "AGF");
    private final WorkItem epic = epic(project);
    private final WorkItem feature = feature(project, epic);

    private static Project project(long id, String key) {
        Project project = new Project(new Team("Core"), new ProjectDetails("AgileFlow", key, null, null, null, null));
        ReflectionTestUtils.setField(project, "id", id);
        return project;
    }

    private static WorkItem epic(Project project) {
        WorkItem epic = new WorkItem(project, WorkItemType.EPIC, null, CONTENT);
        ReflectionTestUtils.setField(epic, "id", 100L);
        return epic;
    }

    private static WorkItem feature(Project project, WorkItem epic) {
        WorkItem feature = new WorkItem(project, WorkItemType.FEATURE, epic, CONTENT);
        ReflectionTestUtils.setField(feature, "id", 200L);
        return feature;
    }

    private static WorkItemContent content(String title) {
        return WorkItemContent.of(title, null, Priority.SHOULD);
    }

    private static WorkItemContent story(Integer points, String criteria) {
        return new WorkItemContent("Plan a sprint", null, Priority.MUST, points, criteria, null);
    }

    private static WorkItemContent task(String hours) {
        return new WorkItemContent("Write the migration", null, Priority.MUST, null, null,
                hours == null ? null : new BigDecimal(hours));
    }

    private WorkItem userStory() {
        return new WorkItem(project, WorkItemType.USER_STORY, feature, story(null, null));
    }

    // --- US-07: epics and features ---

    @Test
    void anEpicWithoutParentStartsNewWithItsContentNormalised() {
        WorkItem created = new WorkItem(project, WorkItemType.EPIC, null, CONTENT);

        assertThat(created.getTitle()).isEqualTo("Sprint planning");
        assertThat(created.getDescription()).isNull();
        assertThat(created.getPriority()).isEqualTo(Priority.MUST);
        assertThat(created.getState()).isEqualTo(WorkItemState.NEW);
        assertThat(created.parentId()).isNull();
    }

    @Test
    void aFeatureSitsUnderAnEpicOfTheSameProject() {
        assertThat(feature.parentId()).isEqualTo(100L);
    }

    @Test
    void anEpicCannotHaveAParent() {
        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.EPIC, epic, CONTENT))
                .isInstanceOf(HierarchyViolationException.class);
    }

    @Test
    void aFeatureWithoutParentIsRefused() {
        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.FEATURE, null, CONTENT))
                .isInstanceOf(HierarchyViolationException.class);
    }

    @Test
    void aFeatureUnderAFeatureIsRefusedWithBothTypesNamed() {
        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.FEATURE, feature, CONTENT))
                .isInstanceOf(HierarchyViolationException.class)
                .hasMessage("A feature must be placed under an epic, not under a feature");
    }

    @Test
    void theParentMustBeInTheSameProject() {
        WorkItem otherProjectEpic = epic(project(2, "WEB"));

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.FEATURE, otherProjectEpic, CONTENT))
                .isInstanceOf(HierarchyViolationException.class)
                .hasMessage("The parent must be in the same project")
                .extracting("field").isEqualTo("parentId");
    }

    @Test
    void acceptsTitlesOfThreeAndTwoHundredCharacters() {
        assertThat(new WorkItem(project, WorkItemType.EPIC, null, content("abc")).getTitle()).hasSize(3);
        assertThat(new WorkItem(project, WorkItemType.EPIC, null, content("a".repeat(200))).getTitle()).hasSize(200);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 201})
    void refusesTitlesOfTwoAndTwoHundredOneCharacters(int length) {
        WorkItemContent tooShortOrLong = content("a".repeat(length));

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.EPIC, null, tooShortOrLong))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("title");
    }

    @Test
    void priorityIsRequired() {
        WorkItemContent noPriority = WorkItemContent.of("Planning", null, null);

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.EPIC, null, noPriority))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("priority");
    }

    @Test
    void editChangesTheContentButNotTheTypeOrParent() {
        feature.edit(WorkItemContent.of("Renamed", "Why", Priority.COULD));

        assertThat(feature.getTitle()).isEqualTo("Renamed");
        assertThat(feature.getDescription()).isEqualTo("Why");
        assertThat(feature.getPriority()).isEqualTo(Priority.COULD);
        assertThat(feature.getType()).isEqualTo(WorkItemType.FEATURE);
        assertThat(feature.parentId()).isEqualTo(100L);
    }

    // --- US-08: user stories ---

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5, 8, 13})
    void aUserStoryUnderAFeatureAcceptsEveryFibonacciValue(int points) {
        WorkItem userStory = new WorkItem(project, WorkItemType.USER_STORY, feature, story(points, " Given… "));

        assertThat(userStory.getStoryPoints()).isEqualTo(points);
        assertThat(userStory.getAcceptanceCriteria()).isEqualTo("Given…");
        assertThat(userStory.getState()).isEqualTo(WorkItemState.NEW);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 4, 21})
    void refusesStoryPointsOutsideTheScale(int points) {
        WorkItemContent outOfScale = story(points, null);

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.USER_STORY, feature, outOfScale))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("storyPoints");
    }

    @Test
    void aUserStoryMayBeCreatedWithoutPointsOrCriteria() {
        WorkItem userStory = new WorkItem(project, WorkItemType.USER_STORY, feature, story(null, "  "));

        assertThat(userStory.getStoryPoints()).isNull();
        assertThat(userStory.getAcceptanceCriteria()).isNull();
    }

    @Test
    void aUserStoryUnderAnEpicIsRefused() {
        WorkItemContent content = story(3, null);

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.USER_STORY, epic, content))
                .isInstanceOf(HierarchyViolationException.class);
    }

    @Test
    void anEpicWithStoryPointsIsRefused() {
        WorkItemContent withPoints = story(3, null);

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.EPIC, null, withPoints))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("storyPoints");
    }

    @Test
    void aFeatureWithAcceptanceCriteriaIsRefused() {
        WorkItemContent withCriteria = story(null, "Given…");

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.FEATURE, epic, withCriteria))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("acceptanceCriteria");
    }

    @Test
    void editingAStoryChangesItsPointsAndCriteria() {
        WorkItem userStory = new WorkItem(project, WorkItemType.USER_STORY, feature, story(null, null));

        userStory.edit(story(8, "Then the sprint starts"));

        assertThat(userStory.getStoryPoints()).isEqualTo(8);
        assertThat(userStory.getAcceptanceCriteria()).isEqualTo("Then the sprint starts");
    }

    // --- US-09: tasks ---

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.5", "6", "999.5"})
    void aTaskUnderAUserStoryAcceptsHoursFromZeroTo999AndAHalf(String hours) {
        WorkItem task = new WorkItem(project, WorkItemType.TASK, userStory(), task(hours));

        assertThat(task.getRemainingHours()).isEqualByComparingTo(hours);
        assertThat(task.getState()).isEqualTo(WorkItemState.NEW);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-0.5", "1000", "2.25", "0.1", "1E-999999999", "1E+999999999"})
    void refusesHoursOutOfRangeOrNotInHalfHourSteps(String hours) {
        WorkItem parent = userStory();
        WorkItemContent invalid = task(hours);

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.TASK, parent, invalid))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Remaining hours must be between 0 and 999.5, in steps of 0.5")
                .extracting("field").isEqualTo("remainingHours");
    }

    @Test
    void aTaskWithoutRemainingHoursIsRefused() {
        WorkItem parent = userStory();
        WorkItemContent noHours = task(null);

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.TASK, parent, noHours))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Remaining hours are required for a task")
                .extracting("field").isEqualTo("remainingHours");
    }

    @Test
    void aUserStoryWithRemainingHoursIsRefused() {
        WorkItemContent withHours = task("6");

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.USER_STORY, feature, withHours))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Only a task has remaining hours")
                .extracting("field").isEqualTo("remainingHours");
    }

    @Test
    void aTaskUnderAFeatureIsRefused() {
        WorkItemContent content = task("6");

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.TASK, feature, content))
                .isInstanceOf(HierarchyViolationException.class);
    }

    @Test
    void editingATaskChangesItsRemainingHours() {
        WorkItem task = new WorkItem(project, WorkItemType.TASK, userStory(), task("6"));

        task.edit(task("2.5"));

        assertThat(task.getRemainingHours()).isEqualByComparingTo("2.5");
    }

    @Test
    void onlyTasksAreOutsideTheProductOwnersHands() {
        assertThat(WorkItemType.TASK.isOwnedByProductOwner()).isFalse();
        assertThat(WorkItemType.EPIC.isOwnedByProductOwner()).isTrue();
        assertThat(WorkItemType.FEATURE.isOwnedByProductOwner()).isTrue();
        assertThat(WorkItemType.USER_STORY.isOwnedByProductOwner()).isTrue();
    }

    // --- US-13: Ready and back to New ---

    private WorkItem storyWith(Integer points, String criteria) {
        return new WorkItem(project, WorkItemType.USER_STORY, feature, story(points, criteria));
    }

    @Test
    void aStoryMeetingTheDefinitionOfReadyBecomesReadyAndCanGoBack() {
        WorkItem ready = storyWith(5, "Given a ready item");

        ready.markReady();
        assertThat(ready.getState()).isEqualTo(WorkItemState.READY);

        ready.backToNew();
        assertThat(ready.getState()).isEqualTo(WorkItemState.NEW);
    }

    @Test
    void aStoryMissingPointsAndCriteriaStaysNewAndNamesBothGaps() {
        WorkItem unready = storyWith(null, null);

        assertThatThrownBy(unready::markReady)
                .isInstanceOf(ConflictException.class)
                .hasMessage("The story does not meet the Definition of Ready")
                .extracting("fieldErrors").asList().extracting("field")
                .containsExactly("storyPoints", "acceptanceCriteria");
        assertThat(unready.getState()).isEqualTo(WorkItemState.NEW);
    }

    @Test
    void aThirteenPointStoryCannotBeReady() {
        WorkItem big = storyWith(13, "Given…");

        assertThatThrownBy(big::markReady).isInstanceOf(ConflictException.class);
    }

    @Test
    void eachTransitionStartsFromItsOwnState() {
        WorkItem ready = storyWith(3, "Given…");
        WorkItem fresh = storyWith(3, "Given…");
        ready.markReady();

        assertThatThrownBy(ready::markReady)
                .isInstanceOf(ConflictException.class)
                .hasMessage("Only a NEW item can be marked Ready; this one is READY");
        assertThatThrownBy(fresh::backToNew)
                .isInstanceOf(ConflictException.class)
                .extracting("fieldErrors").asList().extracting("field").containsExactly("state");
    }

    @Test
    void onlyAUserStoryCanBeMarkedReady() {
        WorkItem task = new WorkItem(project, WorkItemType.TASK, userStory(), task("4"));

        assertThatThrownBy(epic::markReady).isInstanceOf(ConflictException.class)
                .hasMessage("Only a user story can be marked Ready, not an epic");
        assertThatThrownBy(feature::markReady).isInstanceOf(ConflictException.class);
        assertThatThrownBy(task::markReady).isInstanceOf(ConflictException.class);
    }

    @Test
    void aReadyStoryCannotBeEditedOutOfTheDefinitionOfReady() {
        WorkItem ready = storyWith(5, "Given a ready item");
        ready.markReady();
        WorkItemContent withoutCriteria = story(5, " ");
        WorkItemContent tooBig = story(13, "Given a ready item");

        assertThatThrownBy(() -> ready.edit(withoutCriteria))
                .isInstanceOf(ConflictException.class)
                .hasMessage("A story that is READY must keep meeting the Definition of Ready");
        assertThatThrownBy(() -> ready.edit(tooBig)).isInstanceOf(ConflictException.class);
        assertThat(ready.getAcceptanceCriteria()).isEqualTo("Given a ready item");
        assertThat(ready.getStoryPoints()).isEqualTo(5);
    }

    @Test
    void aReadyStoryKeepsItsStateWhenEditedWithinTheDefinition() {
        WorkItem ready = storyWith(5, "Given a ready item");
        ready.markReady();

        ready.edit(story(8, "Given a bigger item"));

        assertThat(ready.getState()).isEqualTo(WorkItemState.READY);
        assertThat(ready.getStoryPoints()).isEqualTo(8);
    }
}
