package com.agileflow.backlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.backlog.domain.Priority;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemContent;
import com.agileflow.backlog.domain.WorkItemType;
import com.agileflow.backlog.infrastructure.WorkItemRepository;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import com.agileflow.identity.infrastructure.UserRepository;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.infrastructure.TeamRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/** US-19 end to end against PostgreSQL and the real Flyway migrations. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AssignmentApiIntegrationTest {

    @Autowired
    TestRestTemplate http;

    @Autowired
    WorkItemRepository workItems;

    @Autowired
    ProjectRepository projects;

    @Autowired
    TeamRepository teams;

    @Autowired
    UserRepository users;

    @Autowired
    JwtTokenIssuer issuer;

    @Autowired
    JdbcTemplate jdbc;

    AppUser lead;
    AppUser po;
    AppUser dev;
    AppUser gone;
    AppUser admin;
    AppUser outsider;
    Project project;
    Project otherProject;
    WorkItem epic;
    WorkItem feature;
    WorkItem story;
    WorkItem task;

    @BeforeEach
    void seed() {
        cleanUp();
        teams.deleteAll();
        users.deleteAll();
        lead = users.save(new AppUser("lead@agileflow.io", "hash", "Lina Lead", SystemRole.OPERATOR));
        po = users.save(new AppUser("po@agileflow.io", "hash", "Nour PO", SystemRole.OPERATOR));
        dev = users.save(new AppUser("dev@agileflow.io", "hash", "Karim Dev", SystemRole.OPERATOR));
        gone = users.save(new AppUser("gone@agileflow.io", "hash", "Sami Gone", SystemRole.OPERATOR));
        admin = users.save(new AppUser("admin@agileflow.io", "hash", "Ali Admin", SystemRole.ADMIN));
        outsider = users.save(new AppUser("out@agileflow.io", "hash", "Omar Out", SystemRole.OPERATOR));
        Team team = new Team("Core");
        team.addMember(lead, ProjectRole.TEAM_LEAD);
        team.addMember(po, ProjectRole.PRODUCT_OWNER);
        team.addMember(dev, ProjectRole.DEVELOPER);
        team.addMember(gone, ProjectRole.DEVELOPER);
        team = teams.saveAndFlush(team);
        gone.deactivate();
        gone = users.save(gone);
        project = projects.saveAndFlush(new Project(team, details("AGF")));
        otherProject = projects.saveAndFlush(new Project(team, details("WEB")));
        epic = workItems.save(new WorkItem(project, WorkItemType.EPIC, null, WorkItemContent.of("Epic", null, Priority.MUST)));
        feature = workItems.save(new WorkItem(project, WorkItemType.FEATURE, epic,
                WorkItemContent.of("Feature", null, Priority.MUST)));
        story = workItems.save(new WorkItem(project, WorkItemType.USER_STORY, feature,
                new WorkItemContent("Plan a sprint", null, Priority.MUST, 3, "Criteria", null)));
        task = workItems.saveAndFlush(new WorkItem(project, WorkItemType.TASK, story,
                new WorkItemContent("Write the migration", null, Priority.MUST, null, null, BigDecimal.ONE)));
    }

    /** Work items and projects reference teams and users: remove them so other classes can clear those. */
    @AfterEach
    void cleanUp() {
        workItems.deleteAllInBatch();
        projects.deleteAllInBatch();
    }

    private static ProjectDetails details(String key) {
        return new ProjectDetails("Project " + key, key, null, null, null, null);
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String path, Object body, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(issuer.issue(actor).value());
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private static Map<String, Object> pair(AppUser assignee, AppUser backup) {
        Map<String, Object> body = new HashMap<>();
        body.put("assigneeId", assignee == null ? null : assignee.getId());
        body.put("backupId", backup == null ? null : backup.getId());
        return body;
    }

    private ResponseEntity<JsonNode> assign(Project p, WorkItem item, Object body, AppUser actor) {
        return call(HttpMethod.PUT, "/api/projects/" + p.getId() + "/work-items/" + item.getId() + "/assignment",
                body, actor);
    }

    private static void assertRefused(ResponseEntity<JsonNode> response, HttpStatus status, String field) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo(field);
    }

    private static JsonNode itemOf(JsonNode backlog, WorkItem item) {
        for (JsonNode node : backlog.get("items")) {
            if (node.get("id").asLong() == item.getId()) {
                return node;
            }
        }
        throw new AssertionError("Item " + item.getId() + " is not in the backlog");
    }

    private WorkItem reload(WorkItem item) {
        return workItems.findById(item.getId()).orElseThrow();
    }

    @Test
    void theTeamLeadAssignsAStoryAndTheBacklogShowsThePair() {
        ResponseEntity<JsonNode> assigned = assign(project, story, pair(dev, po), lead);

        assertThat(assigned.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(assigned.getBody().get("assignee").get("fullName").asText()).isEqualTo("Karim Dev");
        assertThat(assigned.getBody().get("backup").get("id").asLong()).isEqualTo(po.getId());

        JsonNode backlog = call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, dev).getBody();
        JsonNode listed = itemOf(backlog, story);
        assertThat(listed.get("assignee").get("id").asLong()).isEqualTo(dev.getId());
        assertThat(listed.get("backup").get("fullName").asText()).isEqualTo("Nour PO");
        assertThat(backlog.get("canAssign").asBoolean()).isFalse();
    }

    @Test
    void theBacklogListsTheActiveMembersByNameAndCanAssignForTheLeadOrAnAdmin() {
        JsonNode backlog = call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, lead).getBody();

        assertThat(backlog.get("canAssign").asBoolean()).isTrue();
        assertThat(backlog.get("members").findValuesAsText("fullName"))
                .containsExactly("Karim Dev", "Lina Lead", "Nour PO");
        assertThat(call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, admin)
                .getBody().get("canAssign").asBoolean()).isTrue();
    }

    @Test
    void aTaskIsAssignedTooAndAnEmptyBodyClearsThePair() {
        assertThat(assign(project, task, pair(dev, lead), lead).getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<JsonNode> cleared = assign(project, task, Map.of(), lead);

        assertThat(cleared.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cleared.getBody().get("assignee").isNull()).isTrue();
        assertThat(cleared.getBody().get("backup").isNull()).isTrue();
    }

    @Test
    void theAssigneeAndTheBackupMustBeActiveMembersOfTheTeam() {
        assertRefused(assign(project, story, pair(outsider, null), lead), HttpStatus.BAD_REQUEST, "assigneeId");
        assertRefused(assign(project, story, pair(gone, null), lead), HttpStatus.BAD_REQUEST, "assigneeId");
        assertRefused(assign(project, story, Map.of("assigneeId", 999_999), lead), HttpStatus.BAD_REQUEST, "assigneeId");
        assertRefused(assign(project, story, pair(dev, outsider), lead), HttpStatus.BAD_REQUEST, "backupId");
        assertRefused(assign(project, story, pair(dev, gone), lead), HttpStatus.BAD_REQUEST, "backupId");
        assertThat(reload(story).getAssignee()).isNull();
    }

    @Test
    void anUnknownUserAndAnOutsiderGetTheSameAnswer() {
        ResponseEntity<JsonNode> unknown = assign(project, story, Map.of("assigneeId", 999_999), lead);
        ResponseEntity<JsonNode> outside = assign(project, story, pair(outsider, null), lead);

        assertThat(unknown.getBody().get("message")).isEqualTo(outside.getBody().get("message"));
    }

    @Test
    void theBackupIsNeitherTheAssigneeNorAlone() {
        assertRefused(assign(project, story, pair(dev, dev), lead), HttpStatus.BAD_REQUEST, "backupId");
        assertRefused(assign(project, story, pair(null, po), lead), HttpStatus.BAD_REQUEST, "backupId");
    }

    @Test
    void epicsAndFeaturesAreNotAssigned() {
        assertRefused(assign(project, epic, pair(dev, null), lead), HttpStatus.BAD_REQUEST, "assigneeId");
        assertRefused(assign(project, feature, pair(dev, null), lead), HttpStatus.BAD_REQUEST, "assigneeId");
    }

    @Test
    void anAdministratorAssignsToo() {
        assertThat(assign(project, story, pair(dev, null), admin).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // --- Step 6: security ---

    @Test
    void onlyTheTeamLeadOrAnAdminAssignsAndARefusalChangesNothing() {
        assign(project, story, pair(dev, po), lead);

        for (AppUser actor : new AppUser[] {dev, po, outsider}) {
            ResponseEntity<JsonNode> refused = assign(project, story, pair(lead, null), actor);
            assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(reload(story).getAssignee().getId()).isEqualTo(dev.getId());
        assertThat(reload(story).getBackup().getId()).isEqualTo(po.getId());
    }

    @Test
    void theRefusalComesBeforeTheItemIsLookedUp() {
        String unknownItem = "/api/projects/" + project.getId() + "/work-items/999999/assignment";

        assertThat(call(HttpMethod.PUT, unknownItem, pair(dev, null), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.PUT, unknownItem, pair(dev, null), lead).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void anItemIsOnlyAssignedThroughItsOwnProject() {
        assertThat(assign(otherProject, story, pair(dev, null), lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.PUT, "/api/projects/999999/work-items/" + story.getId() + "/assignment",
                pair(dev, null), lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(reload(story).getAssignee()).isNull();
    }

    @Test
    void onlyTheAssigneeAndTheBackupAreReadFromTheBody() {
        Map<String, Object> body = pair(dev, null);
        body.put("state", "DONE");
        body.put("title", "Hijacked");
        body.put("projectId", otherProject.getId());

        ResponseEntity<JsonNode> assigned = assign(project, story, body, lead);

        assertThat(assigned.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(assigned.getBody().get("state").asText()).isEqualTo("NEW");
        assertThat(assigned.getBody().get("title").asText()).isEqualTo("Plan a sprint");
    }

    @Test
    void anAnonymousCallIsRefused() {
        ResponseEntity<JsonNode> anonymous = http.exchange(
                "/api/projects/" + project.getId() + "/work-items/" + story.getId() + "/assignment",
                HttpMethod.PUT, new HttpEntity<>(pair(dev, null)), JsonNode.class);

        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void theDatabaseKeepsTheBackupApartFromTheAssigneeAndOffEpics() {
        assertThatThrownBy(() -> jdbc.update("update work_item set assignee_id = ?, backup_id = ? where id = ?",
                dev.getId(), dev.getId(), story.getId())).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update work_item set backup_id = ? where id = ?",
                po.getId(), story.getId())).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update work_item set assignee_id = ? where id = ?",
                dev.getId(), epic.getId())).isInstanceOf(DataIntegrityViolationException.class);
    }
}
