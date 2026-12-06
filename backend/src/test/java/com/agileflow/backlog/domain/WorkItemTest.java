package com.agileflow.backlog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Rules of a backlog item: hierarchy and project (US-07, US-10), content limits, user story fields (US-08). */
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
}
