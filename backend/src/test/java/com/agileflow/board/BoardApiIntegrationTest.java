package com.agileflow.board;

import static org.assertj.core.api.Assertions.assertThat;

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
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/** The board of the active sprint (US-20) end to end against PostgreSQL and the real Flyway migrations. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BoardApiIntegrationTest {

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
    AppUser dev2;
    AppUser admin;
    AppUser outsider;
    Project project;
    Sprint sprint1;
    Sprint sprint2;
    WorkItem feature;
    WorkItem story;
    WorkItem task;
    WorkItem doneStory;
    WorkItem nextSprintStory;
    WorkItem backlogStory;

    @BeforeEach
    void seed() {
        cleanUp();
        teams.deleteAll();
        users.deleteAll();
        lead = users.save(new AppUser("lead@agileflow.io", "hash", "Lina Lead", SystemRole.OPERATOR));
        po = users.save(new AppUser("po@agileflow.io", "hash", "Nour PO", SystemRole.OPERATOR));
        dev = users.save(new AppUser("dev@agileflow.io", "hash", "Karim Dev", SystemRole.OPERATOR));
        dev2 = users.save(new AppUser("dev2@agileflow.io", "hash", "Rim Dev", SystemRole.OPERATOR));
        admin = users.save(new AppUser("admin@agileflow.io", "hash", "Ali Admin", SystemRole.ADMIN));
        outsider = users.save(new AppUser("out@agileflow.io", "hash", "Omar Out", SystemRole.OPERATOR));
        Team team = new Team("Core");
        team.addMember(lead, ProjectRole.TEAM_LEAD);
        team.addMember(po, ProjectRole.PRODUCT_OWNER);
        team.addMember(dev, ProjectRole.DEVELOPER);
        team.addMember(dev2, ProjectRole.DEVELOPER);
        team = teams.saveAndFlush(team);
        project = projects.saveAndFlush(new Project(team, new ProjectDetails(
                "Project AGF", "AGF", null, null, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30))));
        Release r1 = releases.save(new Release(project.getPlanning(), "R1 Foundations", day(4), LocalDate.of(2027, 2, 26)));
        sprint1 = sprints.save(new Sprint(r1, new SprintDetails("Sprint 1", "Run a sprint", day(4), day(15), 30)));
        sprint2 = sprints.saveAndFlush(new Sprint(r1, new SprintDetails("Sprint 2", null, day(18), day(29), 30)));
        WorkItem epic = workItems.save(new WorkItem(project, WorkItemType.EPIC, null, WorkItemContent.of("Epic", null, Priority.MUST)));
        feature = workItems.save(new WorkItem(project, WorkItemType.FEATURE, epic,
                WorkItemContent.of("Feature", null, Priority.MUST)));
        story = readyStory("Plan a sprint", 5, 0);
        doneStory = readyStory("Log in", 3, 1);
        story.planIn(sprint1.getId());
        story.assign(dev.getId(), dev2.getId());
        story = workItems.save(story);
        doneStory.planIn(sprint1.getId());
        doneStory = workItems.save(doneStory);
        task = new WorkItem(project, WorkItemType.TASK, story,
                new WorkItemContent("Write the migration", null, Priority.MUST, null, null, new BigDecimal("4")));
        task.assign(dev2.getId(), null);
        task = workItems.saveAndFlush(task);
        nextSprintStory = readyStory("Next sprint story", 2, 2);
        nextSprintStory.planIn(sprint2.getId());
        nextSprintStory.assign(dev.getId(), null);
        nextSprintStory = workItems.save(nextSprintStory);
        backlogStory = readyStory("Backlog story", 2, 3);
        backlogStory.assign(dev.getId(), null);
        backlogStory = workItems.saveAndFlush(backlogStory);
        jdbc.update("update sprint set state = 'ACTIVE' where id = ?", sprint1.getId());
        jdbc.update("update work_item set state = 'IN_PROGRESS' where id = ?", task.getId());
        jdbc.update("update work_item set state = 'DONE' where id = ?", doneStory.getId());
    }

    @AfterEach
    void cleanUp() {
        workItems.deleteAllInBatch();
        projects.deleteAllInBatch();
    }

    private static LocalDate day(int january) {
        return LocalDate.of(2027, 1, january);
    }

    private WorkItem readyStory(String title, int points, int rank) {
        WorkItem created = new WorkItem(project, WorkItemType.USER_STORY, feature,
                new WorkItemContent(title, null, Priority.MUST, points, "Criteria", null));
        created.placeLast(rank);
        created.markReady();
        return created;
    }

    ResponseEntity<JsonNode> call(HttpMethod method, String path, Object body, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(issuer.issue(actor).value());
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    String boardPath() {
        return "/api/projects/" + project.getId() + "/board";
    }

    JsonNode board(AppUser actor) {
        return call(HttpMethod.GET, boardPath(), null, actor).getBody();
    }

    static JsonNode card(JsonNode board, WorkItem item) {
        for (JsonNode card : board.get("cards")) {
            if (card.get("item").get("id").asLong() == item.getId()) {
                return card;
            }
        }
        throw new AssertionError("No card for item " + item.getId());
    }

    ResponseEntity<JsonNode> move(String direction, WorkItem item, String from, AppUser actor) {
        return call(HttpMethod.POST, boardPath() + "/items/" + item.getId() + "/" + direction, Map.of("from", from), actor);
    }

    String stateOf(WorkItem item) {
        return workItems.findById(item.getId()).orElseThrow().getState().name();
    }

    static void assertConflictOnState(ResponseEntity<JsonNode> response) {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("state");
    }

    static List<String> titles(JsonNode board) {
        List<String> titles = new ArrayList<>();
        board.get("cards").forEach(card -> titles.add(card.get("item").get("title").asText()));
        return titles;
    }

    @Test
    void theBoardShowsTheActiveSprintAndItsCardsInBacklogOrder() {
        JsonNode board = board(dev);

        assertThat(board.get("sprint").get("name").asText()).isEqualTo("Sprint 1");
        assertThat(board.get("sprint").get("load").asInt()).isEqualTo(8);
        assertThat(titles(board)).containsExactly("Plan a sprint", "Write the migration", "Log in");
        assertThat(card(board, story).get("item").get("state").asText()).isEqualTo("TO_DO");
        assertThat(card(board, task).get("item").get("state").asText()).isEqualTo("IN_PROGRESS");
        assertThat(card(board, doneStory).get("item").get("state").asText()).isEqualTo("DONE");
    }

    @Test
    void aTaskCardCarriesItsStoryAndEachCardItsAssignee() {
        JsonNode board = board(dev);

        assertThat(card(board, task).get("storyTitle").asText()).isEqualTo("Plan a sprint");
        assertThat(card(board, story).get("storyTitle").isNull()).isTrue();
        assertThat(card(board, story).get("item").get("assignee").get("fullName").asText()).isEqualTo("Karim Dev");
    }

    @Test
    void canMoveIsForTheAssigneeAndTheBackupOnly() {
        assertThat(card(board(dev), story).get("canMove").asBoolean()).isTrue();
        assertThat(card(board(dev2), story).get("canMove").asBoolean()).isTrue();
        assertThat(card(board(dev), task).get("canMove").asBoolean()).isFalse();
        assertThat(card(board(lead), story).get("canMove").asBoolean()).isFalse();
        assertThat(card(board(admin), story).get("canMove").asBoolean()).isFalse();
    }

    @Test
    void withoutAnActiveSprintTheBoardIsEmpty() {
        jdbc.update("update sprint set state = 'CLOSED' where id = ?", sprint1.getId());

        JsonNode board = board(dev);

        assertThat(board.get("sprint").isNull()).isTrue();
        assertThat(board.get("cards")).isEmpty();
        assertThat(board.get("projectKey").asText()).isEqualTo("AGF");
    }

    // --- US-21: moves ---

    @Test
    void theAssigneeMovesAStoryForwardAndBackAndGetsTheBoardBack() {
        ResponseEntity<JsonNode> started = move("forward", story, "TO_DO", dev);
        assertThat(started.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(card(started.getBody(), story).get("item").get("state").asText()).isEqualTo("IN_PROGRESS");

        assertThat(move("forward", story, "IN_PROGRESS", dev).getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<JsonNode> back = move("back", story, "IN_REVIEW", dev);

        assertThat(back.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(card(back.getBody(), story).get("item").get("state").asText()).isEqualTo("IN_PROGRESS");
        assertThat(stateOf(story)).isEqualTo("IN_PROGRESS");
    }

    @Test
    void theBackupMovesItToo() {
        assertThat(move("forward", story, "TO_DO", dev2).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(stateOf(story)).isEqualTo("IN_PROGRESS");
    }

    @Test
    void theAssigneeTakesATaskThroughReviewToDone() {
        assertThat(move("forward", task, "IN_PROGRESS", dev2).getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<JsonNode> done = move("forward", task, "IN_REVIEW", dev2);

        assertThat(done.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(card(done.getBody(), task).get("item").get("state").asText()).isEqualTo("DONE");
    }

    @Test
    void theMovesTheTableDoesNotAllowAreRefused() {
        jdbc.update("update work_item set state = 'IN_REVIEW' where id = ?", story.getId());
        jdbc.update("update work_item set assignee_id = ? where id = ?", dev.getId(), doneStory.getId());

        assertConflictOnState(move("forward", story, "IN_REVIEW", dev));
        assertThat(stateOf(story)).isEqualTo("IN_REVIEW");
        assertConflictOnState(move("back", doneStory, "DONE", dev));
        assertConflictOnState(move("forward", doneStory, "DONE", dev));
        assertThat(stateOf(doneStory)).isEqualTo("DONE");
        jdbc.update("update work_item set state = 'TO_DO' where id = ?", story.getId());
        assertConflictOnState(move("back", story, "TO_DO", dev));
    }

    @Test
    void aStaleBoardIsRefusedAndTheItemStaysWhereItIs() {
        move("forward", story, "TO_DO", dev2);

        ResponseEntity<JsonNode> stale = move("forward", story, "TO_DO", dev);

        assertConflictOnState(stale);
        assertThat(stale.getBody().get("message").asText()).contains("IN_PROGRESS");
        assertThat(stateOf(story)).isEqualTo("IN_PROGRESS");
    }

    @Test
    void onlyItemsOfTheActiveSprintMove() {
        assertConflictOnState(move("forward", nextSprintStory, "TO_DO", dev));
        assertConflictOnState(move("forward", backlogStory, "READY", dev));
        jdbc.update("update sprint set state = 'CLOSED' where id = ?", sprint1.getId());
        assertConflictOnState(move("forward", story, "TO_DO", dev));
        assertThat(stateOf(story)).isEqualTo("TO_DO");
    }

    // --- Step 6: security ---

    @Test
    void onlyTheTeamSeesTheBoard() {
        assertThat(call(HttpMethod.GET, boardPath(), null, outsider).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, boardPath(), null, admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/api/projects/999999/board", null, dev).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange(boardPath(), HttpMethod.GET, HttpEntity.EMPTY, JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void anotherProjectsActiveSprintNeverShowsHere() {
        Project other = projects.saveAndFlush(new Project(project.getTeam(), new ProjectDetails(
                "Project WEB", "WEB", null, null, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30))));

        JsonNode board = call(HttpMethod.GET, "/api/projects/" + other.getId() + "/board", null, dev).getBody();

        assertThat(board.get("sprint").isNull()).isTrue();
        assertThat(board.get("cards")).isEmpty();
    }

    @Test
    void onlyTheAssigneeOrTheBackupMovesAnItem() {
        for (AppUser other : List.of(lead, po, admin)) {
            assertThat(move("forward", story, "TO_DO", other).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(move("back", task, "IN_PROGRESS", dev).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(move("forward", story, "TO_DO", outsider).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(stateOf(story)).isEqualTo("TO_DO");
        assertThat(stateOf(task)).isEqualTo("IN_PROGRESS");
    }

    @Test
    void anItemIsOnlyMovedThroughItsOwnProject() {
        Project other = projects.saveAndFlush(new Project(project.getTeam(), new ProjectDetails(
                "Project WEB", "WEB", null, null, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30))));
        String otherPath = "/api/projects/" + other.getId() + "/board/items/" + story.getId() + "/forward";

        assertThat(call(HttpMethod.POST, otherPath, Map.of("from", "TO_DO"), dev).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.POST, boardPath() + "/items/999999/forward", Map.of("from", "TO_DO"), dev)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(stateOf(story)).isEqualTo("TO_DO");
    }

    @Test
    void aMoveWithoutAReadableFromIsRefused() {
        String path = boardPath() + "/items/" + story.getId() + "/forward";

        ResponseEntity<JsonNode> missing = call(HttpMethod.POST, path, Map.of(), dev);
        ResponseEntity<JsonNode> unknown = call(HttpMethod.POST, path, Map.of("from", "SOMEWHERE"), dev);

        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missing.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("from");
        assertThat(unknown.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(unknown.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("from");
        assertThat(stateOf(story)).isEqualTo("TO_DO");
    }
}
