package com.agileflow.backlog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Assignee and backup of a story or a task (US-19). */
class WorkItemAssignmentTest {

    private final AppUser lead = user(1L, "Lina Lead");
    private final AppUser dev = user(2L, "Karim Dev");
    private final AppUser po = user(3L, "Nour PO");
    private final AppUser leaver = user(4L, "Sami Gone");
    private final Project project = project();
    private final WorkItem epic = new WorkItem(project, WorkItemType.EPIC, null, WorkItemContent.of("Epic", null, Priority.MUST));
    private final WorkItem feature = withId(new WorkItem(project, WorkItemType.FEATURE, withId(epic, 10L),
            WorkItemContent.of("Feature", null, Priority.MUST)), 20L);
    private final WorkItem story = withId(new WorkItem(project, WorkItemType.USER_STORY, feature,
            new WorkItemContent("Story", null, Priority.MUST, 3, "Criteria", null)), 30L);

    private static AppUser user(long id, String name) {
        AppUser user = new AppUser("u" + id + "@agileflow.io", "hash", name, SystemRole.OPERATOR);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static WorkItem withId(WorkItem item, long id) {
        ReflectionTestUtils.setField(item, "id", id);
        return item;
    }

    private Project project() {
        Team team = new Team("Core");
        team.addMember(lead, ProjectRole.TEAM_LEAD);
        team.addMember(dev, ProjectRole.DEVELOPER);
        team.addMember(po, ProjectRole.PRODUCT_OWNER);
        team.addMember(leaver, ProjectRole.DEVELOPER);
        leaver.deactivate();
        Project created = new Project(team, new ProjectDetails("AgileFlow", "AGF", null, null, null, null));
        ReflectionTestUtils.setField(created, "id", 1L);
        return created;
    }

    private static void assertRefusedOn(Runnable action, String field) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessRuleException.class)
                .extracting(e -> ((BusinessRuleException) e).getField())
                .isEqualTo(field);
    }

    @Test
    void aStoryGetsAnAssigneeAndABackupFromTheTeam() {
        story.assign(2L, 3L);

        assertThat(story.getAssignee()).isSameAs(dev);
        assertThat(story.getBackup()).isSameAs(po);
    }

    @Test
    void aTaskIsAssignedToo() {
        WorkItem task = new WorkItem(project, WorkItemType.TASK, story,
                new WorkItemContent("Task", null, Priority.MUST, null, null, java.math.BigDecimal.ONE));

        task.assign(1L, null);

        assertThat(task.getAssignee()).isSameAs(lead);
        assertThat(task.getBackup()).isNull();
    }

    @Test
    void epicsAndFeaturesAreNotAssigned() {
        assertRefusedOn(() -> epic.assign(2L, null), "assigneeId");
        assertRefusedOn(() -> feature.assign(2L, null), "assigneeId");
        assertThat(epic.isAssignable()).isFalse();
    }

    @Test
    void anOutsiderAnUnknownUserOrADeactivatedMemberIsRefusedAlike() {
        assertRefusedOn(() -> story.assign(99L, null), "assigneeId");
        assertRefusedOn(() -> story.assign(4L, null), "assigneeId");
        assertRefusedOn(() -> story.assign(2L, 99L), "backupId");
        assertRefusedOn(() -> story.assign(2L, 4L), "backupId");
        assertThat(story.getAssignee()).isNull();
    }

    @Test
    void theBackupIsNeverTheAssigneeNorAlone() {
        assertRefusedOn(() -> story.assign(2L, 2L), "backupId");
        assertRefusedOn(() -> story.assign(null, 3L), "backupId");
    }

    @Test
    void aRefusedAssignmentKeepsThePreviousPair() {
        story.assign(2L, 3L);

        assertRefusedOn(() -> story.assign(1L, 1L), "backupId");

        assertThat(story.getAssignee()).isSameAs(dev);
        assertThat(story.getBackup()).isSameAs(po);
    }

    @Test
    void twoNullsClearThePair() {
        story.assign(2L, 3L);

        story.assign(null, null);

        assertThat(story.getAssignee()).isNull();
        assertThat(story.getBackup()).isNull();
    }

    @Test
    void theAssigneeAndTheBackupWorkOnTheItemNobodyElse() {
        story.assign(2L, 3L);

        assertThat(story.isWorkedOnBy(2L)).isTrue();
        assertThat(story.isWorkedOnBy(3L)).isTrue();
        assertThat(story.isWorkedOnBy(1L)).isFalse();
        assertThat(story.isWorkedOnBy(null)).isFalse();
        assertThat(feature.isWorkedOnBy(2L)).isFalse();
    }
}
