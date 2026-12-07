package com.agileflow.planning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.backlog.domain.Priority;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemContent;
import com.agileflow.backlog.domain.WorkItemState;
import com.agileflow.backlog.domain.WorkItemType;
import com.agileflow.backlog.infrastructure.WorkItemRepository;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import com.agileflow.identity.infrastructure.UserRepository;
import com.agileflow.planning.domain.Release;
import com.agileflow.planning.domain.Sprint;
import com.agileflow.planning.domain.SprintDetails;
import com.agileflow.planning.infrastructure.ReleaseRepository;
import com.agileflow.planning.infrastructure.SprintRepository;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.infrastructure.TeamRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/** US-16 end to end against PostgreSQL and the real Flyway migrations. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SprintPlanningApiIntegrationTest {

    @Autowired
    TestRestTemplate http;

    @Autowired
    WorkItemRepository workItems;

    @Autowired
    SprintRepository sprints;

    @Autowired
    ReleaseRepository releases;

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
    AppUser admin;
    AppUser outsider;
    Project project;
    Project otherProject;
    Sprint sprint1;
    Sprint sprint2;
    Sprint otherSprint;
    WorkItem feature;
    WorkItem ready5;
    WorkItem task1;
    WorkItem task2;

    @BeforeEach
    void seed() {
        cleanUp();
        teams.deleteAll();
        users.deleteAll();
        lead = users.save(new AppUser("lead@agileflow.io", "hash", "Lina Lead", SystemRole.OPERATOR));
        po = users.save(new AppUser("po@agileflow.io", "hash", "Nour PO", SystemRole.OPERATOR));
        dev = users.save(new AppUser("dev@agileflow.io", "hash", "Karim Dev", SystemRole.OPERATOR));
        admin = users.save(new AppUser("admin@agileflow.io", "hash", "Ali Admin", SystemRole.ADMIN));
        outsider = users.save(new AppUser("out@agileflow.io", "hash", "Omar Out", SystemRole.OPERATOR));
        Team team = new Team("Core");
        team.addMember(lead, ProjectRole.TEAM_LEAD);
        team.addMember(po, ProjectRole.PRODUCT_OWNER);
        team.addMember(dev, ProjectRole.DEVELOPER);
        team = teams.saveAndFlush(team);
        project = projects.saveAndFlush(new Project(team, details("AGF")));
        otherProject = projects.saveAndFlush(new Project(team, details("WEB")));
        Release r1 = releases.save(new Release(project.getPlanning(), "R1 Foundations", day(4), LocalDate.of(2027, 2, 26)));
        sprint1 = sprints.save(new Sprint(r1, new SprintDetails("Sprint 1", null, day(4), day(15), 30)));
        sprint2 = sprints.save(new Sprint(r1, new SprintDetails("Sprint 2", null, day(18), day(29), 10)));
        Release otherRelease = releases.save(
                new Release(otherProject.getPlanning(), "R1 Foundations", day(4), LocalDate.of(2027, 2, 26)));
        otherSprint = sprints.saveAndFlush(new Sprint(otherRelease, new SprintDetails("Sprint 1", null, day(4), day(15), 30)));
        WorkItem epic = workItems.save(new WorkItem(project, WorkItemType.EPIC, null, content("Planning")));
        feature = workItems.save(new WorkItem(project, WorkItemType.FEATURE, epic, content("Sprints")));
        ready5 = workItems.save(readyStory("Plan a sprint", 5));
        task1 = workItems.save(task(ready5, "Write the migration"));
        task2 = workItems.saveAndFlush(task(ready5, "Draw the screen"));
    }

    /** Work items reference sprints and projects; projects take their planning, releases and sprints along. */
    @AfterEach
    void cleanUp() {
        workItems.deleteAllInBatch();
        projects.deleteAllInBatch();
    }

    private static LocalDate day(int january) {
        return LocalDate.of(2027, 1, january);
    }

    private static ProjectDetails details(String key) {
        return new ProjectDetails("Project " + key, key, null, null, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30));
    }

    private static WorkItemContent content(String title) {
        return WorkItemContent.of(title, null, Priority.MUST);
    }

    private WorkItem readyStory(String title, int points) {
        WorkItem story = newStory(title, points);
        story.markReady();
        return story;
    }

    private WorkItem newStory(String title, int points) {
        WorkItem story = new WorkItem(project, WorkItemType.USER_STORY, feature,
                new WorkItemContent(title, null, Priority.MUST, points, "Criteria", null));
        story.placeLast((int) workItems.count());
        return story;
    }

    private WorkItem task(WorkItem story, String title) {
        return new WorkItem(project, WorkItemType.TASK, story,
                new WorkItemContent(title, null, Priority.MUST, null, null, BigDecimal.ONE));
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String path, Object body, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(issuer.issue(actor).value());
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private static String sprintPath(Project p, Sprint s) {
        return "/api/projects/" + p.getId() + "/sprints/" + s.getId();
    }

    private ResponseEntity<JsonNode> plan(Sprint s, WorkItem item, AppUser actor) {
        return call(HttpMethod.POST, sprintPath(project, s) + "/items", Map.of("workItemId", item.getId()), actor);
    }

    private ResponseEntity<JsonNode> unplan(Sprint s, WorkItem item, AppUser actor) {
        return call(HttpMethod.DELETE, sprintPath(project, s) + "/items/" + item.getId(), null, actor);
    }

    private WorkItem reload(WorkItem item) {
        return workItems.findById(item.getId()).orElseThrow();
    }

    private static void assertConflictOnState(ResponseEntity<JsonNode> response) {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("state");
    }

    private static List<String> titles(JsonNode items) {
        List<String> titles = new ArrayList<>();
        items.forEach(item -> titles.add(item.get("title").asText()));
        return titles;
    }

    @Test
    void theTeamLeadPlansAReadyStoryAndItsTasksFollowIt() {
        ResponseEntity<JsonNode> planned = plan(sprint1, ready5, lead);

        assertThat(planned.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(planned.getBody().get("sprint").get("load").asInt()).isEqualTo(5);
        assertThat(titles(planned.getBody().get("stories"))).containsExactly("Plan a sprint");
        assertThat(planned.getBody().get("candidates")).isEmpty();
        assertThat(reload(ready5).getState()).isEqualTo(WorkItemState.TO_DO);
        for (WorkItem task : List.of(task1, task2)) {
            assertThat(reload(task).getState()).isEqualTo(WorkItemState.TO_DO);
            assertThat(reload(task).getSprintId()).isEqualTo(sprint1.getId());
        }
    }

    @Test
    void theSprintScreenListsTheReadyStoriesInBacklogOrderAndThePlanningShowsEachLoad() {
        workItems.save(newStory("Not ready yet", 3));
        workItems.saveAndFlush(readyStory("Close a sprint", 3));
        plan(sprint1, ready5, lead);

        JsonNode view = call(HttpMethod.GET, sprintPath(project, sprint2), null, dev).getBody();
        assertThat(view.get("canManage").asBoolean()).isFalse();
        assertThat(view.get("sprint").get("load").asInt()).isZero();
        assertThat(titles(view.get("candidates"))).containsExactly("Close a sprint");

        JsonNode planning = call(HttpMethod.GET, "/api/projects/" + project.getId() + "/planning", null, dev).getBody();
        JsonNode listed = planning.get("releases").get(0).get("sprints");
        assertThat(listed.get(0).get("load").asInt()).isEqualTo(5);
        assertThat(listed.get(1).get("load").asInt()).isZero();
    }

    @Test
    void onlyAReadyUserStoryIsPlanned() {
        WorkItem fresh = workItems.saveAndFlush(newStory("Not ready yet", 3));

        assertConflictOnState(plan(sprint1, fresh, lead));
        assertConflictOnState(plan(sprint1, feature, lead));
        assertConflictOnState(plan(sprint1, task1, lead));
        assertThat(reload(fresh).getSprintId()).isNull();
    }

    @Test
    void aStoryAlreadyInASprintIsNotPlannedAgain() {
        plan(sprint1, ready5, lead);

        assertConflictOnState(plan(sprint2, ready5, lead));
        assertThat(reload(ready5).getSprintId()).isEqualTo(sprint1.getId());
    }

    @Test
    void unplanningBringsTheStoryBackToReadyAndItsTasksToNew() {
        plan(sprint1, ready5, lead);

        ResponseEntity<JsonNode> unplanned = unplan(sprint1, ready5, lead);

        assertThat(unplanned.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(unplanned.getBody().get("sprint").get("load").asInt()).isZero();
        assertThat(titles(unplanned.getBody().get("candidates"))).containsExactly("Plan a sprint");
        assertThat(reload(ready5).getState()).isEqualTo(WorkItemState.READY);
        assertThat(reload(task1).getState()).isEqualTo(WorkItemState.NEW);
        assertThat(reload(task1).getSprintId()).isNull();
    }

    @Test
    void onlyAStoryOfThisSprintIsTakenOut() {
        assertThat(unplan(sprint1, ready5, lead).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        plan(sprint1, ready5, lead);
        assertThat(unplan(sprint2, ready5, lead).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(reload(ready5).getSprintId()).isEqualTo(sprint1.getId());
    }

    @Test
    void planningBeyondTheCapacityIsAllowedAndShown() {
        WorkItem eight = workItems.saveAndFlush(readyStory("Big story", 8));

        plan(sprint2, ready5, lead);
        ResponseEntity<JsonNode> over = plan(sprint2, eight, lead);

        assertThat(over.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(over.getBody().get("sprint").get("load").asInt()).isEqualTo(13);
        assertThat(over.getBody().get("sprint").get("capacity").asInt()).isEqualTo(10);
    }

    @Test
    void aTaskCreatedUnderAPlannedStoryJoinsItsSprint() {
        plan(sprint1, ready5, lead);
        Map<String, Object> body = new HashMap<>();
        body.put("type", "TASK");
        body.put("parentId", ready5.getId());
        body.put("title", "Write the tests");
        body.put("priority", "MUST");
        body.put("remainingHours", 2);

        JsonNode created = call(HttpMethod.POST, "/api/projects/" + project.getId() + "/work-items", body, dev).getBody();

        assertThat(created.get("state").asText()).isEqualTo("TO_DO");
        assertThat(workItems.findById(created.get("id").asLong()).orElseThrow().getSprintId()).isEqualTo(sprint1.getId());
    }

    @Test
    void aStartedOrClosedSprintKeepsWhatItHolds() {
        plan(sprint1, ready5, lead);
        WorkItem other = workItems.saveAndFlush(readyStory("Close a sprint", 3));

        for (String state : List.of("ACTIVE", "CLOSED")) {
            jdbc.update("update sprint set state = ? where id = ?", state, sprint1.getId());
            assertConflictOnState(plan(sprint1, other, lead));
            assertConflictOnState(unplan(sprint1, ready5, lead));
        }
        assertThat(reload(ready5).getSprintId()).isEqualTo(sprint1.getId());
        assertThat(reload(other).getSprintId()).isNull();
    }

    @Test
    void aMissingStoryIsRefusedOnItsField() {
        ResponseEntity<JsonNode> missing = call(HttpMethod.POST, sprintPath(project, sprint1) + "/items", Map.of(), lead);

        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missing.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("workItemId");
    }

    @Test
    void theDatabaseKeepsTheSprintAndTheStateInStep() {
        assertThatThrownBy(() -> jdbc.update("update work_item set sprint_id = ? where id = ?",
                sprint1.getId(), ready5.getId())).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update work_item set state = 'TO_DO' where id = ?", ready5.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // --- US-17: start ---

    private ResponseEntity<JsonNode> start(Sprint s, AppUser actor) {
        return call(HttpMethod.POST, sprintPath(project, s) + "/start", null, actor);
    }

    @Test
    void theTeamLeadStartsASprintWithinItsCapacity() {
        plan(sprint1, ready5, lead);

        ResponseEntity<JsonNode> started = start(sprint1, lead);

        assertThat(started.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(started.getBody().get("sprint").get("state").asText()).isEqualTo("ACTIVE");
        assertThat(sprints.findById(sprint1.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void aLoadEqualToTheCapacityStartsAndOneOverItIsRefusedWithTheGap() {
        WorkItem five = workItems.saveAndFlush(readyStory("Five more", 5));
        WorkItem one = workItems.saveAndFlush(readyStory("One more", 1));
        plan(sprint2, ready5, lead);
        plan(sprint2, five, lead);
        plan(sprint2, one, lead);

        ResponseEntity<JsonNode> over = start(sprint2, lead);
        assertThat(over.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(over.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("load");
        assertThat(over.getBody().get("message").asText()).contains("11 points", "capacity of 10", "take 1 points out");

        unplan(sprint2, one, lead);
        assertThat(start(sprint2, lead).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void oneActiveSprintAtATimeNamedInTheRefusal() {
        plan(sprint1, ready5, lead);
        start(sprint1, lead);
        WorkItem other = workItems.saveAndFlush(readyStory("Close a sprint", 3));
        plan(sprint2, other, lead);

        ResponseEntity<JsonNode> second = start(sprint2, lead);

        assertConflictOnState(second);
        assertThat(second.getBody().get("message").asText()).contains("Sprint 1");
        assertThat(sprints.findById(sprint2.getId()).orElseThrow().getState().name()).isEqualTo("PLANNED");
    }

    @Test
    void anEmptyOrStartedSprintDoesNotStart() {
        ResponseEntity<JsonNode> empty = start(sprint1, lead);
        assertThat(empty.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(empty.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("load");

        plan(sprint1, ready5, lead);
        start(sprint1, lead);
        assertConflictOnState(start(sprint1, lead));
    }

    @Test
    void theDatabaseKeepsOneActiveSprintPerProject() {
        jdbc.update("update sprint set state = 'ACTIVE' where id = ?", sprint1.getId());

        assertThatThrownBy(() -> jdbc.update("update sprint set state = 'ACTIVE' where id = ?", sprint2.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // --- US-18: close ---

    private ResponseEntity<JsonNode> close(Sprint s, AppUser actor) {
        return call(HttpMethod.POST, sprintPath(project, s) + "/close", null, actor);
    }

    private void setState(WorkItem item, String state) {
        jdbc.update("update work_item set state = ? where id = ?", state, item.getId());
    }

    /** Sprint 1 active with a Done 5-point story, and a 3-point story In progress with a Done and a started task. */
    private WorkItem activeSprintHalfDone() {
        WorkItem three = workItems.saveAndFlush(readyStory("Close a sprint", 3));
        plan(sprint1, ready5, lead);
        plan(sprint1, three, lead);
        start(sprint1, lead);
        setState(task1, "DONE");
        setState(task2, "DONE");
        setState(ready5, "DONE");
        WorkItem planned = reload(three);
        WorkItem doneTask = workItems.save(task(planned, "Done task"));
        WorkItem startedTask = workItems.saveAndFlush(task(planned, "Started task"));
        setState(three, "IN_PROGRESS");
        setState(doneTask, "DONE");
        setState(startedTask, "IN_PROGRESS");
        return three;
    }

    @Test
    void closingKeepsWhatIsDoneAndSendsTheRestBackWithASummary() {
        WorkItem three = activeSprintHalfDone();
        List<WorkItem> tasksOfThree = workItems.findByParentIdOrderByRankAscIdAsc(three.getId());

        ResponseEntity<JsonNode> closed = close(sprint1, lead);

        assertThat(closed.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode summary = closed.getBody().get("summary");
        assertThat(summary.get("doneStories").asInt()).isEqualTo(1);
        assertThat(summary.get("donePoints").asInt()).isEqualTo(5);
        assertThat(summary.get("returnedStories").asInt()).isEqualTo(1);
        assertThat(summary.get("returnedPoints").asInt()).isEqualTo(3);
        assertThat(closed.getBody().get("plan").get("sprint").get("state").asText()).isEqualTo("CLOSED");
        assertThat(titles(closed.getBody().get("plan").get("stories"))).containsExactly("Plan a sprint");

        assertThat(reload(ready5).getState()).isEqualTo(WorkItemState.DONE);
        assertThat(reload(ready5).getSprintId()).isEqualTo(sprint1.getId());
        assertThat(reload(three).getState()).isEqualTo(WorkItemState.READY);
        assertThat(reload(three).getSprintId()).isNull();
        assertThat(reload(tasksOfThree.get(0)).getState()).isEqualTo(WorkItemState.DONE);
        assertThat(reload(tasksOfThree.get(0)).getSprintId()).isEqualTo(sprint1.getId());
        assertThat(reload(tasksOfThree.get(1)).getState()).isEqualTo(WorkItemState.NEW);
        assertThat(reload(tasksOfThree.get(1)).getSprintId()).isNull();
    }

    @Test
    void aReturnedStoryCanBePlannedAgainAndAnotherSprintCanStart() {
        WorkItem three = activeSprintHalfDone();
        close(sprint1, lead);

        JsonNode next = call(HttpMethod.GET, sprintPath(project, sprint2), null, lead).getBody();
        assertThat(titles(next.get("candidates"))).containsExactly("Close a sprint");
        assertThat(plan(sprint2, three, lead).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(start(sprint2, lead).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void onlyTheActiveSprintCloses() {
        assertConflictOnState(close(sprint1, lead));
        activeSprintHalfDone();
        close(sprint1, lead);
        assertConflictOnState(close(sprint1, lead));
    }

    @Test
    void onlyTheTeamLeadOrAnAdminClosesAndARefusalMovesNothing() {
        WorkItem three = activeSprintHalfDone();

        for (AppUser actor : List.of(dev, po, outsider)) {
            assertThat(close(sprint1, actor).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(sprints.findById(sprint1.getId()).orElseThrow().isActive()).isTrue();
        assertThat(reload(three).getState()).isEqualTo(WorkItemState.IN_PROGRESS);
        assertThat(close(sprint1, admin).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void aSprintIsOnlyClosedThroughItsOwnProject() {
        String unknown = "/api/projects/" + project.getId() + "/sprints/999999/close";

        assertThat(call(HttpMethod.POST, unknown, null, dev).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, unknown, null, lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(close(otherSprint, lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // --- Step 6: security ---

    @Test
    void onlyTheTeamLeadOrAnAdminPlansAndARefusalChangesNothing() {
        for (AppUser actor : List.of(dev, po, outsider)) {
            assertThat(plan(sprint1, ready5, actor).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(reload(ready5).getState()).isEqualTo(WorkItemState.READY);

        assertThat(plan(sprint1, ready5, admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        for (AppUser actor : List.of(dev, po, outsider)) {
            assertThat(unplan(sprint1, ready5, actor).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(reload(ready5).getSprintId()).isEqualTo(sprint1.getId());
    }

    @Test
    void theRefusalComesBeforeTheSprintIsLookedUp() {
        String unknownSprint = "/api/projects/" + project.getId() + "/sprints/999999/items";
        Map<String, Object> body = Map.of("workItemId", ready5.getId());

        assertThat(call(HttpMethod.POST, unknownSprint, body, dev).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, unknownSprint, body, lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void aSprintAndAStoryAreOnlyReachedThroughTheirOwnProject() {
        assertThat(plan(otherSprint, ready5, lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.GET, sprintPath(project, otherSprint), null, lead).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.POST, sprintPath(otherProject, otherSprint) + "/items",
                Map.of("workItemId", ready5.getId()), lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.GET, "/api/projects/999999/sprints/" + sprint1.getId(), null, lead)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(reload(ready5).getSprintId()).isNull();
    }

    @Test
    void anOutsiderCannotReadASprint() {
        assertThat(call(HttpMethod.GET, sprintPath(project, sprint1), null, outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void onlyTheStoryIsReadFromTheBody() {
        Map<String, Object> body = new HashMap<>();
        body.put("workItemId", ready5.getId());
        body.put("state", "DONE");
        body.put("sprintId", sprint2.getId());

        ResponseEntity<JsonNode> planned = call(HttpMethod.POST, sprintPath(project, sprint1) + "/items", body, lead);

        assertThat(planned.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reload(ready5).getState()).isEqualTo(WorkItemState.TO_DO);
        assertThat(reload(ready5).getSprintId()).isEqualTo(sprint1.getId());
    }

    @Test
    void anAnonymousCallIsRefused() {
        ResponseEntity<JsonNode> anonymous = http.exchange(sprintPath(project, sprint1) + "/items", HttpMethod.POST,
                new HttpEntity<>(Map.of("workItemId", ready5.getId())), JsonNode.class);

        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void onlyTheTeamLeadOrAnAdminStartsASprint() {
        plan(sprint1, ready5, lead);
        for (AppUser actor : List.of(dev, po, outsider)) {
            assertThat(start(sprint1, actor).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(sprints.findById(sprint1.getId()).orElseThrow().isActive()).isFalse();
        assertThat(start(sprint1, admin).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void aSprintIsOnlyStartedThroughItsOwnProject() {
        String unknown = "/api/projects/" + project.getId() + "/sprints/999999/start";

        assertThat(call(HttpMethod.POST, unknown, null, dev).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, unknown, null, lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(start(otherSprint, lead).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(sprints.findById(otherSprint.getId()).orElseThrow().isActive()).isFalse();
    }
}
