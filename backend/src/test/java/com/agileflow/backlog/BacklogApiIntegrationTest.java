package com.agileflow.backlog;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemState;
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
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** US-07 end to end against PostgreSQL and the real Flyway migrations. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BacklogApiIntegrationTest {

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

    AppUser po;
    AppUser dev;
    AppUser outsider;
    Project project;
    Project otherProject;

    @BeforeEach
    void seed() {
        cleanUp();
        teams.deleteAll();
        users.deleteAll();
        po = users.save(new AppUser("po@agileflow.io", "hash", "Nour PO", SystemRole.OPERATOR));
        dev = users.save(new AppUser("dev@agileflow.io", "hash", "Karim Dev", SystemRole.OPERATOR));
        outsider = users.save(new AppUser("out@agileflow.io", "hash", "Omar Out", SystemRole.OPERATOR));
        Team team = new Team("Core");
        team.addMember(po, ProjectRole.PRODUCT_OWNER);
        team.addMember(dev, ProjectRole.DEVELOPER);
        team = teams.saveAndFlush(team);
        project = projects.saveAndFlush(new Project(team, details("AGF")));
        otherProject = projects.saveAndFlush(new Project(team, details("WEB")));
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

    private static String items(Project p) {
        return "/api/projects/" + p.getId() + "/work-items";
    }

    private static Map<String, Object> item(String type, Long parentId, String title) {
        Map<String, Object> body = new HashMap<>();
        body.put("type", type);
        body.put("parentId", parentId);
        body.put("title", title);
        body.put("priority", "MUST");
        return body;
    }

    private long createEpic(Project p) {
        return call(HttpMethod.POST, items(p), item("EPIC", null, "Sprint planning"), po).getBody().get("id").asLong();
    }

    @Test
    void theProductOwnerCreatesAnEpicAndAFeatureUnderIt() {
        ResponseEntity<JsonNode> epic = call(HttpMethod.POST, items(project), item("EPIC", null, "Sprint planning"), po);
        assertThat(epic.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(epic.getBody().get("state").asText()).isEqualTo("NEW");
        long epicId = epic.getBody().get("id").asLong();

        ResponseEntity<JsonNode> feature = call(HttpMethod.POST, items(project), item("FEATURE", epicId, "Releases"), po);
        assertThat(feature.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(feature.getBody().get("parentId").asLong()).isEqualTo(epicId);

        JsonNode backlog = call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, po).getBody();
        assertThat(backlog.get("canEdit").asBoolean()).isTrue();
        assertThat(backlog.get("items")).hasSize(2);
    }

    @Test
    void theHierarchyIsEnforcedOnParentId() {
        long epicId = createEpic(project);

        assertParentRefused(item("EPIC", epicId, "Nested epic"));
        assertParentRefused(item("FEATURE", null, "Orphan feature"));
        long featureId = call(HttpMethod.POST, items(project), item("FEATURE", epicId, "Releases"), po)
                .getBody().get("id").asLong();
        assertParentRefused(item("FEATURE", featureId, "Feature in a feature"));
    }

    @Test
    void theParentMustBeInTheSameProjectAndExist() {
        long otherEpic = createEpic(otherProject);

        assertParentRefused(item("FEATURE", otherEpic, "Cross project"));
        assertThat(call(HttpMethod.POST, items(project), item("FEATURE", 999_999L, "Unknown"), po).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void validatesTitleLengthAndPriority() {
        assertThat(call(HttpMethod.POST, items(project), item("EPIC", null, "ab"), po).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.POST, items(project), item("EPIC", null, "a".repeat(201)), po).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        Map<String, Object> noPriority = item("EPIC", null, "Planning");
        noPriority.remove("priority");
        ResponseEntity<JsonNode> refused = call(HttpMethod.POST, items(project), noPriority, po);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("priority");
    }

    @Test
    void editChangesTheContentOnly() {
        long epicId = createEpic(project);

        ResponseEntity<JsonNode> edited = call(HttpMethod.PUT, items(project) + "/" + epicId,
                Map.of("title", "Renamed epic", "priority", "COULD"), po);

        assertThat(edited.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(edited.getBody().get("title").asText()).isEqualTo("Renamed epic");
        assertThat(edited.getBody().get("priority").asText()).isEqualTo("COULD");
        assertThat(edited.getBody().get("type").asText()).isEqualTo("EPIC");
    }

    @Test
    void aWorkItemIsOnlyReachableThroughItsOwnProject() {
        long epicId = createEpic(project);

        assertThat(call(HttpMethod.GET, items(otherProject) + "/" + epicId, null, po).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    // --- US-08: user stories ---

    private long createFeature(Project p) {
        long epicId = createEpic(p);
        return call(HttpMethod.POST, items(p), item("FEATURE", epicId, "Releases"), po).getBody().get("id").asLong();
    }

    private static Map<String, Object> story(Long featureId, Object points, String criteria) {
        Map<String, Object> body = item("USER_STORY", featureId, "Plan a sprint");
        body.put("storyPoints", points);
        body.put("acceptanceCriteria", criteria);
        return body;
    }

    @Test
    void theProductOwnerCreatesAStoryUnderAFeatureWithPointsAndCriteria() {
        long featureId = createFeature(project);

        ResponseEntity<JsonNode> created = call(HttpMethod.POST, items(project),
                story(featureId, 5, "Given a ready item, when planned, then the load grows"), po);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().get("state").asText()).isEqualTo("NEW");
        assertThat(created.getBody().get("storyPoints").asInt()).isEqualTo(5);
        assertThat(created.getBody().get("acceptanceCriteria").asText()).startsWith("Given a ready item");
    }

    @Test
    void storyPointsFollowTheFibonacciScale() {
        long featureId = createFeature(project);

        assertThat(call(HttpMethod.POST, items(project), story(featureId, 13, null), po).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        ResponseEntity<JsonNode> refused = call(HttpMethod.POST, items(project), story(featureId, 4, null), po);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("storyPoints");
    }

    @Test
    void aStoryMustSitUnderAFeatureAndOnlyAStoryHasPoints() {
        long epicId = createEpic(project);

        assertParentRefused(story(epicId, 3, null));
        Map<String, Object> featureWithPoints = item("FEATURE", epicId, "Releases");
        featureWithPoints.put("storyPoints", 3);
        ResponseEntity<JsonNode> refused = call(HttpMethod.POST, items(project), featureWithPoints, po);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("storyPoints");
    }

    @Test
    void editingAStoryChangesItsPointsAndCriteria() {
        long storyId = call(HttpMethod.POST, items(project), story(createFeature(project), null, null), po)
                .getBody().get("id").asLong();
        Map<String, Object> changes = new HashMap<>(Map.of("title", "Plan a sprint", "priority", "MUST"));
        changes.put("storyPoints", 8);
        changes.put("acceptanceCriteria", "Then the sprint starts");

        ResponseEntity<JsonNode> edited = call(HttpMethod.PUT, items(project) + "/" + storyId, changes, po);

        assertThat(edited.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(edited.getBody().get("storyPoints").asInt()).isEqualTo(8);
    }

    @Test
    void onlyTheProductOwnerCreatesStoriesAndCriteriaAreLimitedTo4000Characters() {
        long featureId = createFeature(project);

        assertThat(call(HttpMethod.POST, items(project), story(featureId, 3, null), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        ResponseEntity<JsonNode> tooLong = call(HttpMethod.POST, items(project), story(featureId, 3, "a".repeat(4001)), po);
        assertThat(tooLong.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(tooLong.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("acceptanceCriteria");
    }

    @Test
    void aTeamMemberWhoIsNotTheProductOwnerReadsButCannotCreateOrEdit() {
        long epicId = createEpic(project);

        assertThat(call(HttpMethod.POST, items(project), item("EPIC", null, "Developer epic"), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.PUT, items(project) + "/" + epicId,
                        Map.of("title", "Hijacked", "priority", "WONT"), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        JsonNode backlog = call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, dev).getBody();
        assertThat(backlog.get("canEdit").asBoolean()).isFalse();
        assertThat(backlog.get("items").get(0).get("title").asText()).isEqualTo("Sprint planning");
    }

    @Test
    void someoneOutsideTheTeamCannotReadOrChangeTheBacklog() {
        long epicId = createEpic(project);

        assertThat(call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, items(project) + "/" + epicId, null, outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, items(project), item("EPIC", null, "Intruder"), outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void refusesAnAnonymousCall() {
        assertThat(http.getForEntity("/api/projects/" + project.getId() + "/backlog", JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // --- US-09: tasks ---

    private long createStory(Project p) {
        return call(HttpMethod.POST, items(p), story(createFeature(p), 3, null), po).getBody().get("id").asLong();
    }

    private static Map<String, Object> task(Long storyId, Object hours) {
        Map<String, Object> body = item("TASK", storyId, "Write the migration");
        body.put("remainingHours", hours);
        return body;
    }

    private void assertHoursRefused(Map<String, Object> body) {
        ResponseEntity<JsonNode> refused = call(HttpMethod.POST, items(project), body, po);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("remainingHours");
    }

    @Test
    void aTaskUnderAStoryCarriesItsRemainingHoursFromZeroTo999AndAHalf() {
        long storyId = createStory(project);

        ResponseEntity<JsonNode> created = call(HttpMethod.POST, items(project), task(storyId, 6), po);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().get("type").asText()).isEqualTo("TASK");
        assertThat(created.getBody().get("parentId").asLong()).isEqualTo(storyId);
        assertThat(created.getBody().get("remainingHours").decimalValue()).isEqualByComparingTo("6");
        assertThat(call(HttpMethod.POST, items(project), task(storyId, 0), po).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(call(HttpMethod.POST, items(project), task(storyId, 999.5), po).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void remainingHoursAreRequiredWithinTheirRangeAndInHalfHourSteps() {
        long storyId = createStory(project);

        assertHoursRefused(task(storyId, -1));
        assertHoursRefused(task(storyId, 1000));
        assertHoursRefused(task(storyId, 2.25));
        assertHoursRefused(task(storyId, null));
    }

    @Test
    void aTaskMustSitUnderAStoryAndOnlyATaskHasHours() {
        long featureId = createFeature(project);

        assertParentRefused(task(featureId, 6));
        Map<String, Object> storyWithHours = story(featureId, 3, null);
        storyWithHours.put("remainingHours", 6);
        assertHoursRefused(storyWithHours);
    }

    @Test
    void editingATaskChangesItsRemainingHours() {
        long taskId = call(HttpMethod.POST, items(project), task(createStory(project), 6), po)
                .getBody().get("id").asLong();
        Map<String, Object> changes = new HashMap<>(Map.of("title", "Write the migration", "priority", "MUST"));
        changes.put("remainingHours", 2.5);

        ResponseEntity<JsonNode> edited = call(HttpMethod.PUT, items(project) + "/" + taskId, changes, po);

        assertThat(edited.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(edited.getBody().get("remainingHours").decimalValue()).isEqualByComparingTo("2.5");
    }

    @Test
    void aDeveloperOfTheTeamSplitsAStoryIntoTasksAndEditsThem() {
        long storyId = createStory(project);

        ResponseEntity<JsonNode> created = call(HttpMethod.POST, items(project), task(storyId, 4), dev);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long taskId = created.getBody().get("id").asLong();

        Map<String, Object> changes = new HashMap<>(Map.of("title", "Write the migration", "priority", "MUST"));
        changes.put("remainingHours", 1.5);
        ResponseEntity<JsonNode> edited = call(HttpMethod.PUT, items(project) + "/" + taskId, changes, dev);
        assertThat(edited.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(edited.getBody().get("remainingHours").decimalValue()).isEqualByComparingTo("1.5");

        JsonNode backlog = call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, dev).getBody();
        assertThat(backlog.get("canEdit").asBoolean()).isFalse();
        assertThat(backlog.get("canEditTasks").asBoolean()).isTrue();
    }

    @Test
    void aDeveloperStillCannotCreateOrEditAnythingAboveATask() {
        long featureId = createFeature(project);
        long storyId = createStory(project);
        long epicId = createEpic(project);

        assertThat(call(HttpMethod.POST, items(project), item("EPIC", null, "Developer epic"), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, items(project), item("FEATURE", epicId, "Developer feature"), dev)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, items(project), story(featureId, 3, null), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.PUT, items(project) + "/" + storyId,
                        Map.of("title", "Hijacked", "priority", "WONT"), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void someoneOutsideTheTeamCannotCreateOrEditATask() {
        long storyId = createStory(project);
        long taskId = call(HttpMethod.POST, items(project), task(storyId, 6), po).getBody().get("id").asLong();
        Map<String, Object> changes = new HashMap<>(Map.of("title", "Intruder", "priority", "MUST"));
        changes.put("remainingHours", 0);

        assertThat(call(HttpMethod.POST, items(project), task(storyId, 6), outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.PUT, items(project) + "/" + taskId, changes, outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(workItems.findById(taskId).orElseThrow().getRemainingHours()).isEqualByComparingTo("6");
    }

    // --- US-11: ranked backlog ---

    private long create(Map<String, Object> body) {
        return call(HttpMethod.POST, items(project), body, po).getBody().get("id").asLong();
    }

    private ResponseEntity<JsonNode> move(long id, Object rank, AppUser actor) {
        Map<String, Object> body = new HashMap<>();
        body.put("rank", rank);
        return call(HttpMethod.PATCH, items(project) + "/" + id + "/rank", body, actor);
    }

    private List<String> backlogTitles(String type) {
        JsonNode backlog = call(HttpMethod.GET, "/api/projects/" + project.getId() + "/backlog", null, po).getBody();
        List<String> titles = new ArrayList<>();
        backlog.get("items").forEach(item -> {
            if (item.get("type").asText().equals(type)) {
                titles.add(item.get("title").asText());
            }
        });
        return titles;
    }

    @Test
    void newItemsGoLastAmongTheirSiblingsAndTheBacklogIsListedByRank() {
        long epicId = createEpic(project);
        ResponseEntity<JsonNode> first = call(HttpMethod.POST, items(project), item("FEATURE", epicId, "Feature one"), po);
        ResponseEntity<JsonNode> second = call(HttpMethod.POST, items(project), item("FEATURE", epicId, "Feature two"), po);

        assertThat(first.getBody().get("rank").asInt()).isZero();
        assertThat(second.getBody().get("rank").asInt()).isEqualTo(1);
        assertThat(backlogTitles("FEATURE")).containsExactly("Feature one", "Feature two");
    }

    @Test
    void theProductOwnerMovesTheThirdFeatureFirst() {
        long epicId = createEpic(project);
        create(item("FEATURE", epicId, "Feature one"));
        create(item("FEATURE", epicId, "Feature two"));
        long third = create(item("FEATURE", epicId, "Feature three"));

        ResponseEntity<JsonNode> moved = move(third, 0, po);

        assertThat(moved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(moved.getBody()).extracting(node -> node.get("title").asText())
                .containsExactly("Feature three", "Feature one", "Feature two");
        assertThat(moved.getBody()).extracting(node -> node.get("rank").asInt()).containsExactly(0, 1, 2);
        assertThat(backlogTitles("FEATURE")).containsExactly("Feature three", "Feature one", "Feature two");
    }

    @Test
    void aRankOutsideTheGroupOrMissingIsRefused() {
        long epicId = createEpic(project);
        long feature = create(item("FEATURE", epicId, "Feature one"));
        create(item("FEATURE", epicId, "Feature two"));

        for (Object rank : new Object[] {-1, 2, null}) {
            ResponseEntity<JsonNode> refused = move(feature, rank, po);
            assertThat(refused.getStatusCode()).as("rank %s", rank).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("rank");
        }
    }

    @Test
    void movingInsideOneGroupLeavesEveryOtherGroupAndTheParentAlone() {
        long epicA = createEpic(project);
        long epicB = create(item("EPIC", null, "Second epic"));
        create(item("FEATURE", epicA, "A one"));
        long aTwo = create(item("FEATURE", epicA, "A two"));
        create(item("FEATURE", epicB, "B one"));
        create(item("FEATURE", epicB, "B two"));

        JsonNode moved = move(aTwo, 0, po).getBody();

        assertThat(moved.get(0).get("parentId").asLong()).isEqualTo(epicA);
        assertThat(backlogTitles("FEATURE")).containsExactly("A two", "B one", "A one", "B two");
        assertThat(backlogTitles("EPIC")).containsExactly("Sprint planning", "Second epic");
    }

    @Test
    void aDeveloperReordersTasksButNotStories() {
        long storyId = createStory(project);
        long secondStory = create(story(call(HttpMethod.GET, items(project) + "/" + storyId, null, po)
                .getBody().get("parentId").asLong(), 2, null));
        create(task(storyId, 1));
        long secondTask = create(task(storyId, 2));

        ResponseEntity<JsonNode> taskMoved = move(secondTask, 0, dev);
        assertThat(taskMoved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(taskMoved.getBody().get(0).get("id").asLong()).isEqualTo(secondTask);

        assertThat(move(secondStory, 0, dev).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(workItems.findById(secondStory).orElseThrow().getRank()).isEqualTo(1);
    }

    @Test
    void someoneOutsideTheTeamCannotReorderAnything() {
        long epicId = createEpic(project);
        create(item("FEATURE", epicId, "Feature one"));
        long second = create(item("FEATURE", epicId, "Feature two"));
        long taskId = create(task(createStory(project), 3));

        assertThat(move(second, 0, outsider).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(move(taskId, 0, outsider).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(workItems.findById(second).orElseThrow().getRank()).isEqualTo(1);
        assertThat(workItems.findById(taskId).orElseThrow().getRank()).isZero();
    }

    @Test
    void anItemOfAnotherProjectIsNotFoundThroughThisOne() {
        long otherEpic = call(HttpMethod.POST, items(otherProject), item("EPIC", null, "Elsewhere"), po)
                .getBody().get("id").asLong();

        assertThat(move(otherEpic, 0, po).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // --- US-13: Ready and back to New ---

    private ResponseEntity<JsonNode> transition(long id, String action, AppUser actor) {
        return call(HttpMethod.POST, items(project) + "/" + id + "/" + action, null, actor);
    }

    private static List<String> fieldsOf(ResponseEntity<JsonNode> response) {
        List<String> fields = new ArrayList<>();
        response.getBody().get("fieldErrors").forEach(error -> fields.add(error.get("field").asText()));
        return fields;
    }

    @Test
    void theProductOwnerMarksAStoryReadyAndSendsItBack() {
        long storyId = create(story(createFeature(project), 5, "Given a ready item"));

        ResponseEntity<JsonNode> ready = transition(storyId, "ready", po);
        assertThat(ready.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ready.getBody().get("state").asText()).isEqualTo("READY");

        ResponseEntity<JsonNode> back = transition(storyId, "back-to-new", po);
        assertThat(back.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(back.getBody().get("state").asText()).isEqualTo("NEW");
    }

    @Test
    void aStoryOutsideTheDefinitionOfReadyGetsA409NamingEveryGap() {
        long featureId = createFeature(project);
        long bare = create(story(featureId, null, null));
        long big = create(story(featureId, 13, "Given…"));

        ResponseEntity<JsonNode> refused = transition(bare, "ready", po);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(fieldsOf(refused)).containsExactly("storyPoints", "acceptanceCriteria");

        ResponseEntity<JsonNode> tooBig = transition(big, "ready", po);
        assertThat(tooBig.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(fieldsOf(tooBig)).containsExactly("storyPoints");
    }

    @Test
    void aTransitionFromTheWrongStateOrOnAnotherTypeIsA409OnState() {
        long featureId = createFeature(project);
        long storyId = create(story(featureId, 3, "Given…"));
        long taskId = create(task(storyId, 2));

        assertThat(fieldsOf(transition(storyId, "back-to-new", po))).containsExactly("state");
        transition(storyId, "ready", po);
        ResponseEntity<JsonNode> twice = transition(storyId, "ready", po);
        assertThat(twice.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(fieldsOf(twice)).containsExactly("state");
        for (long other : new long[] {featureId, taskId}) {
            ResponseEntity<JsonNode> refused = transition(other, "ready", po);
            assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(fieldsOf(refused)).containsExactly("state");
        }
    }

    @Test
    void aReadyStoryCannotBeEditedOutOfTheDefinitionOfReady() {
        long storyId = create(story(createFeature(project), 5, "Given a ready item"));
        transition(storyId, "ready", po);
        Map<String, Object> changes = new HashMap<>(Map.of("title", "Plan a sprint", "priority", "MUST"));
        changes.put("storyPoints", 13);
        changes.put("acceptanceCriteria", "Given a ready item");

        ResponseEntity<JsonNode> refused = call(HttpMethod.PUT, items(project) + "/" + storyId, changes, po);

        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(fieldsOf(refused)).containsExactly("storyPoints");
        WorkItem unchanged = workItems.findById(storyId).orElseThrow();
        assertThat(unchanged.getStoryPoints()).isEqualTo(5);
        assertThat(unchanged.getState()).isEqualTo(WorkItemState.READY);
    }

    @Test
    void onlyTheProductOwnerDecidesWhenAStoryIsReady() {
        long featureId = createFeature(project);
        long newStory = create(story(featureId, 5, "Given…"));
        long readyStory = create(story(featureId, 3, "Given…"));
        transition(readyStory, "ready", po);

        for (AppUser intruder : List.of(dev, outsider)) {
            assertThat(transition(newStory, "ready", intruder).getStatusCode())
                    .as("%s marks Ready", intruder.getEmail()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(transition(readyStory, "back-to-new", intruder).getStatusCode())
                    .as("%s sends back", intruder.getEmail()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(workItems.findById(newStory).orElseThrow().getState()).isEqualTo(WorkItemState.NEW);
        assertThat(workItems.findById(readyStory).orElseThrow().getState()).isEqualTo(WorkItemState.READY);
    }

    @Test
    void anItemOfAnotherProjectCannotBeMarkedReadyThroughThisOne() {
        long otherEpic = call(HttpMethod.POST, items(otherProject), item("EPIC", null, "Elsewhere"), po)
                .getBody().get("id").asLong();

        assertThat(transition(otherEpic, "ready", po).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private void assertParentRefused(Map<String, Object> body) {
        ResponseEntity<JsonNode> refused = call(HttpMethod.POST, items(project), body, po);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("parentId");
    }
}
