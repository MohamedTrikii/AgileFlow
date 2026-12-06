package com.agileflow.backlog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WorkItemTest {

    private static final WorkItemContent CONTENT = new WorkItemContent("  Sprint planning  ", "  ", Priority.MUST);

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

    @Test
    void anEpicWithoutParentStartsNewWithItsContentNormalised() {
        WorkItem epic = new WorkItem(project(1, "AGF"), WorkItemType.EPIC, null, CONTENT);

        assertThat(epic.getTitle()).isEqualTo("Sprint planning");
        assertThat(epic.getDescription()).isNull();
        assertThat(epic.getPriority()).isEqualTo(Priority.MUST);
        assertThat(epic.getState()).isEqualTo(WorkItemState.NEW);
        assertThat(epic.parentId()).isNull();
    }

    @Test
    void aFeatureSitsUnderAnEpicOfTheSameProject() {
        Project project = project(1, "AGF");
        WorkItem feature = new WorkItem(project, WorkItemType.FEATURE, epic(project), CONTENT);

        assertThat(feature.parentId()).isEqualTo(100L);
    }

    @Test
    void anEpicCannotHaveAParent() {
        Project project = project(1, "AGF");

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.EPIC, epic(project), CONTENT))
                .isInstanceOf(HierarchyViolationException.class);
    }

    @Test
    void aFeatureNeedsAnEpicParent() {
        Project project = project(1, "AGF");
        WorkItem feature = new WorkItem(project, WorkItemType.FEATURE, epic(project), CONTENT);

        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.FEATURE, null, CONTENT))
                .isInstanceOf(HierarchyViolationException.class);
        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.FEATURE, feature, CONTENT))
                .isInstanceOf(HierarchyViolationException.class)
                .hasMessage("A feature must be placed under an epic, not under a feature");
    }

    @Test
    void theParentMustBeInTheSameProject() {
        WorkItem otherProjectEpic = epic(project(2, "WEB"));

        assertThatThrownBy(() -> new WorkItem(project(1, "AGF"), WorkItemType.FEATURE, otherProjectEpic, CONTENT))
                .isInstanceOf(HierarchyViolationException.class)
                .hasMessage("The parent must be in the same project")
                .extracting("field").isEqualTo("parentId");
    }

    @Test
    void titleLimitsAreThreeAndTwoHundredCharacters() {
        Project project = project(1, "AGF");

        assertThat(new WorkItem(project, WorkItemType.EPIC, null, content("abc")).getTitle()).hasSize(3);
        assertThat(new WorkItem(project, WorkItemType.EPIC, null, content("a".repeat(200))).getTitle()).hasSize(200);
        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.EPIC, null, content("ab")))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("title");
        assertThatThrownBy(() -> new WorkItem(project, WorkItemType.EPIC, null, content("a".repeat(201))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void priorityIsRequired() {
        assertThatThrownBy(() -> new WorkItem(
                        project(1, "AGF"), WorkItemType.EPIC, null, new WorkItemContent("Planning", null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("field").isEqualTo("priority");
    }

    @Test
    void editChangesTheContentButNotTheTypeOrParent() {
        Project project = project(1, "AGF");
        WorkItem feature = new WorkItem(project, WorkItemType.FEATURE, epic(project), CONTENT);

        feature.edit(new WorkItemContent("Renamed", "Why", Priority.COULD));

        assertThat(feature.getTitle()).isEqualTo("Renamed");
        assertThat(feature.getDescription()).isEqualTo("Why");
        assertThat(feature.getPriority()).isEqualTo(Priority.COULD);
        assertThat(feature.getType()).isEqualTo(WorkItemType.FEATURE);
        assertThat(feature.parentId()).isEqualTo(100L);
    }

    private static WorkItemContent content(String title) {
        return new WorkItemContent(title, null, Priority.SHOULD);
    }
}
