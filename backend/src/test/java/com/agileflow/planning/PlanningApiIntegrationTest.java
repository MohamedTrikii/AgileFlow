package com.agileflow.planning;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import com.agileflow.identity.infrastructure.UserRepository;
import com.agileflow.planning.infrastructure.ReleaseRepository;
import com.agileflow.planning.infrastructure.SprintRepository;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.infrastructure.TeamRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.HashMap;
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

/** US-14 end to end against PostgreSQL and the real Flyway migrations. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PlanningApiIntegrationTest {

    @Autowired
    TestRestTemplate http;

    @Autowired
    ReleaseRepository releases;

    @Autowired
    SprintRepository sprints;

    @Autowired
    ProjectRepository projects;

    @Autowired
    TeamRepository teams;

    @Autowired
    UserRepository users;

    @Autowired
    JwtTokenIssuer issuer;

    AppUser lead;
    AppUser po;
    AppUser dev;
    AppUser admin;
    AppUser outsider;
    Project project;
    Project otherProject;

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
        project = projects.saveAndFlush(new Project(team, new ProjectDetails(
                "Project AGF", "AGF", null, null, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30))));
        otherProject = projects.saveAndFlush(new Project(team, new ProjectDetails(
                "Project WEB", "WEB", null, null, null, null)));
    }

    /** Releases go with their project's planning (ON DELETE CASCADE); projects reference teams and users. */
    @AfterEach
    void cleanUp() {
        projects.deleteAllInBatch();
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String path, Object body, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(issuer.issue(actor).value());
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private static String releasesOf(Project p) {
        return "/api/projects/" + p.getId() + "/releases";
    }

    private static String planningOf(Project p) {
        return "/api/projects/" + p.getId() + "/planning";
    }

    private static Map<String, Object> release(String name, String start, String end) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("startDate", start);
        body.put("endDate", end);
        return body;
    }

    private ResponseEntity<JsonNode> create(Project p, Map<String, Object> body, AppUser actor) {
        return call(HttpMethod.POST, releasesOf(p), body, actor);
    }

    private static void assertRefused(ResponseEntity<JsonNode> response, HttpStatus status, String field) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo(field);
    }

    @Test
    void theTeamLeadCreatesAReleaseAndEveryMemberSeesIt() {
        ResponseEntity<JsonNode> created = create(project, release("  R1 Foundations ", "2027-01-04", "2027-02-26"), lead);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getHeaders().getLocation()).hasToString(planningOf(project));
        assertThat(created.getBody().get("name").asText()).isEqualTo("R1 Foundations");
        assertThat(created.getBody().get("startDate").asText()).isEqualTo("2027-01-04");
        assertThat(created.getBody().get("endDate").asText()).isEqualTo("2027-02-26");
        assertThat(created.getBody().get("weeks").asLong()).isEqualTo(8);

        JsonNode planning = call(HttpMethod.GET, planningOf(project), null, dev).getBody();
        assertThat(planning.get("projectKey").asText()).isEqualTo("AGF");
        assertThat(planning.get("canManage").asBoolean()).isFalse();
        assertThat(planning.get("releases")).hasSize(1);
    }

    @Test
    void nameAndDatesAreValidated() {
        assertRefused(create(project, release(null, "2027-01-04", "2027-02-26"), lead), HttpStatus.BAD_REQUEST, "name");
        assertRefused(create(project, release("R1", "2027-01-04", "2027-02-26"), lead), HttpStatus.BAD_REQUEST, "name");
        assertRefused(create(project, release("a".repeat(81), "2027-01-04", "2027-02-26"), lead),
                HttpStatus.BAD_REQUEST, "name");
        assertRefused(create(project, release("Release 1", null, "2027-02-26"), lead), HttpStatus.BAD_REQUEST, "startDate");
        assertRefused(create(project, release("Release 1", "2027-01-04", null), lead), HttpStatus.BAD_REQUEST, "endDate");
        assertThat(create(project, release("Release 1", "2027-13-45", "2027-02-26"), lead).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(releases.count()).isZero();
    }

    @Test
    void theEndMustBeAfterTheStart() {
        assertRefused(create(project, release("Release 1", "2027-01-04", "2027-01-04"), lead),
                HttpStatus.BAD_REQUEST, "endDate");
        assertRefused(create(project, release("Release 1", "2027-02-26", "2027-01-04"), lead),
                HttpStatus.BAD_REQUEST, "endDate");
    }

    @Test
    void aReleaseStaysInsideTheProjectsDates() {
        assertRefused(create(project, release("Early", "2026-12-20", "2027-02-26"), lead),
                HttpStatus.BAD_REQUEST, "startDate");
        assertRefused(create(project, release("Late", "2027-05-03", "2027-07-01"), lead),
                HttpStatus.BAD_REQUEST, "endDate");
        assertThat(create(project, release("Whole project", "2027-01-01", "2027-06-30"), lead).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void namesAreUniqueInAProjectIgnoringCase() {
        create(project, release("R1 Foundations", "2027-01-04", "2027-02-26"), lead);

        assertRefused(create(project, release("r1 FOUNDATIONS", "2027-03-01", "2027-04-30"), lead),
                HttpStatus.CONFLICT, "name");
        assertThat(create(otherProject, release("R1 Foundations", "2027-03-01", "2027-04-30"), lead).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void releasesNeverShareADay() {
        create(project, release("R1 Foundations", "2027-01-04", "2027-02-26"), lead);

        ResponseEntity<JsonNode> overlap = create(project, release("R2 Planning", "2027-02-26", "2027-04-30"), lead);
        assertRefused(overlap, HttpStatus.CONFLICT, "startDate");
        assertThat(overlap.getBody().get("message").asText()).contains("R1 Foundations");
        assertThat(create(project, release("R2 Planning", "2027-02-27", "2027-04-30"), lead).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void thePlanningListsReleasesByStartDateAndCanManageOnlyForTheLeadOrAnAdmin() {
        create(project, release("R2 Planning", "2027-03-01", "2027-04-30"), lead);
        create(project, release("R1 Foundations", "2027-01-04", "2027-02-26"), admin);

        JsonNode planning = call(HttpMethod.GET, planningOf(project), null, lead).getBody();
        assertThat(planning.get("canManage").asBoolean()).isTrue();
        assertThat(planning.get("releases").get(0).get("name").asText()).isEqualTo("R1 Foundations");
        assertThat(planning.get("releases").get(1).get("name").asText()).isEqualTo("R2 Planning");

        assertThat(call(HttpMethod.GET, planningOf(project), null, admin).getBody().get("canManage").asBoolean())
                .isTrue();
        assertThat(call(HttpMethod.GET, planningOf(project), null, po).getBody().get("canManage").asBoolean())
                .isFalse();
        assertThat(call(HttpMethod.GET, planningOf(otherProject), null, lead).getBody().get("releases")).isEmpty();
    }

    // --- Sprints (US-15) ---

    private long createR1() {
        return create(project, release("R1 Foundations", "2027-01-04", "2027-02-26"), lead).getBody().get("id").asLong();
    }

    private static String sprintsOf(Project p, long releaseId) {
        return releasesOf(p) + "/" + releaseId + "/sprints";
    }

    private static Map<String, Object> sprint(String name, String start, String end, Object capacity) {
        Map<String, Object> body = release(name, start, end);
        body.put("capacity", capacity);
        return body;
    }

    private ResponseEntity<JsonNode> createSprint(long releaseId, Map<String, Object> body, AppUser actor) {
        return call(HttpMethod.POST, sprintsOf(project, releaseId), body, actor);
    }

    @Test
    void theTeamLeadCreatesAPlannedSprintInARelease() {
        long r1 = createR1();
        Map<String, Object> body = sprint("  Sprint 1 ", "2027-01-04", "2027-01-15", 30);
        body.put("goal", "  A team lead plans releases and sprints ");

        ResponseEntity<JsonNode> created = createSprint(r1, body, lead);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode sprint = created.getBody();
        assertThat(sprint.get("releaseId").asLong()).isEqualTo(r1);
        assertThat(sprint.get("name").asText()).isEqualTo("Sprint 1");
        assertThat(sprint.get("goal").asText()).isEqualTo("A team lead plans releases and sprints");
        assertThat(sprint.get("capacity").asInt()).isEqualTo(30);
        assertThat(sprint.get("state").asText()).isEqualTo("PLANNED");
    }

    @Test
    void sprintFieldsAreValidated() {
        long r1 = createR1();

        assertRefused(createSprint(r1, sprint("S1", "2027-01-04", "2027-01-15", 30), lead), HttpStatus.BAD_REQUEST, "name");
        assertRefused(createSprint(r1, sprint("a".repeat(81), "2027-01-04", "2027-01-15", 30), lead),
                HttpStatus.BAD_REQUEST, "name");
        Map<String, Object> longGoal = sprint("Sprint 1", "2027-01-04", "2027-01-15", 30);
        longGoal.put("goal", "g".repeat(501));
        assertRefused(createSprint(r1, longGoal, lead), HttpStatus.BAD_REQUEST, "goal");
        assertRefused(createSprint(r1, sprint("Sprint 1", null, "2027-01-15", 30), lead), HttpStatus.BAD_REQUEST, "startDate");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-13-45", 30), lead),
                HttpStatus.BAD_REQUEST, "endDate");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", null), lead),
                HttpStatus.BAD_REQUEST, "capacity");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 0), lead),
                HttpStatus.BAD_REQUEST, "capacity");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 1000), lead),
                HttpStatus.BAD_REQUEST, "capacity");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 2.5), lead),
                HttpStatus.BAD_REQUEST, "capacity");
        assertThat(call(HttpMethod.GET, planningOf(project), null, lead).getBody()
                .get("releases").get(0).get("sprints")).isEmpty();
    }

    @Test
    void aSprintLastsAtMostFourWeeksInsideItsRelease() {
        long r1 = createR1();

        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-04", 30), lead),
                HttpStatus.BAD_REQUEST, "endDate");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-02-01", 30), lead),
                HttpStatus.BAD_REQUEST, "endDate");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-01-03", "2027-01-15", 30), lead),
                HttpStatus.BAD_REQUEST, "startDate");
        assertRefused(createSprint(r1, sprint("Sprint 1", "2027-02-15", "2027-02-27", 30), lead),
                HttpStatus.BAD_REQUEST, "endDate");
        assertThat(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-31", 30), lead).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void sprintNamesAreUniqueInTheProjectAndSprintsNeverShareADay() {
        long r1 = createR1();
        long r2 = create(project, release("R2 Planning", "2027-03-01", "2027-04-30"), lead).getBody().get("id").asLong();
        createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), lead);

        assertRefused(createSprint(r2, sprint("sprint 1", "2027-03-01", "2027-03-12", 30), lead),
                HttpStatus.CONFLICT, "name");
        ResponseEntity<JsonNode> overlap = createSprint(r1, sprint("Sprint 2", "2027-01-15", "2027-01-29", 30), lead);
        assertRefused(overlap, HttpStatus.CONFLICT, "startDate");
        assertThat(overlap.getBody().get("message").asText()).contains("Sprint 1");
        assertThat(createSprint(r1, sprint("Sprint 2", "2027-01-18", "2027-01-29", 30), lead).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void thePlanningListsEachReleaseWithItsSprintsByStartDate() {
        long r1 = createR1();
        long r2 = create(project, release("R2 Planning", "2027-03-01", "2027-04-30"), lead).getBody().get("id").asLong();
        createSprint(r1, sprint("Sprint 2", "2027-01-18", "2027-01-29", 25), lead);
        createSprint(r2, sprint("Sprint 3", "2027-03-01", "2027-03-12", 20), admin);
        createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), lead);

        JsonNode releasesJson = call(HttpMethod.GET, planningOf(project), null, dev).getBody().get("releases");
        assertThat(releasesJson.get(0).get("sprints").findValuesAsText("name")).containsExactly("Sprint 1", "Sprint 2");
        assertThat(releasesJson.get(1).get("sprints").findValuesAsText("name")).containsExactly("Sprint 3");
        assertThat(releasesJson.get(1).get("sprints").get(0).get("capacity").asInt()).isEqualTo(20);
    }

    // --- Security (step 6) ---

    @Test
    void onlyTheTeamLeadOrAnAdminCreatesAReleaseAndARefusalCreatesNothing() {
        assertThat(create(project, release("Dev release", "2027-01-04", "2027-02-26"), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(create(project, release("PO release", "2027-01-04", "2027-02-26"), po).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(releases.count()).isZero();

        assertThat(create(project, release("Admin release", "2027-01-04", "2027-02-26"), admin).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void aRefusalSaysNothingAboutTheExistingReleases() {
        create(project, release("R1 Foundations", "2027-01-04", "2027-02-26"), lead);

        ResponseEntity<JsonNode> refused = create(project, release("R1 Foundations", "2027-01-04", "2027-02-26"), dev);
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(refused.getBody().toString()).doesNotContain("Foundations").doesNotContain("2027");
    }

    @Test
    void someoneOutsideTheTeamNeitherReadsNorPlans() {
        create(project, release("R1 Foundations", "2027-01-04", "2027-02-26"), lead);

        ResponseEntity<JsonNode> read = call(HttpMethod.GET, planningOf(project), null, outsider);
        assertThat(read.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(read.getBody().toString()).doesNotContain("R1 Foundations");
        assertThat(create(project, release("R2 Planning", "2027-03-01", "2027-04-30"), outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(releases.count()).isEqualTo(1);
    }

    @Test
    void anUnknownProjectIsNotFound() {
        assertThat(call(HttpMethod.GET, "/api/projects/999999/planning", null, admin).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.POST, "/api/projects/999999/releases",
                release("R1 Foundations", "2027-01-04", "2027-02-26"), admin).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void extraFieldsCannotPlaceAReleaseInAnotherProject() {
        Map<String, Object> body = release("R1 Foundations", "2027-01-04", "2027-02-26");
        body.put("id", 424242);
        body.put("planningId", otherProject.getPlanning().getId());
        body.put("projectId", otherProject.getId());

        ResponseEntity<JsonNode> created = create(project, body, lead);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().get("id").asLong()).isNotEqualTo(424242);
        assertThat(call(HttpMethod.GET, planningOf(project), null, lead).getBody().get("releases")).hasSize(1);
        assertThat(call(HttpMethod.GET, planningOf(otherProject), null, lead).getBody().get("releases")).isEmpty();
    }

    @Test
    void refusesAnAnonymousCall() {
        assertThat(http.getForEntity(planningOf(project), JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(http.postForEntity(releasesOf(project), release("R1 Foundations", "2027-01-04", "2027-02-26"),
                JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void onlyTheTeamLeadOrAnAdminCreatesASprintAndARefusalCreatesNothing() {
        long r1 = createR1();

        assertThat(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), po).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(sprints.count()).isZero();
        assertThat(createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), admin).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void aRefusedCallerLearnsNothingAboutTheReleases() {
        long r1 = createR1();

        ResponseEntity<JsonNode> unknownRelease = createSprint(999_999L, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), dev);
        ResponseEntity<JsonNode> knownRelease = createSprint(r1, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), dev);

        assertThat(unknownRelease.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(knownRelease.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(knownRelease.getBody().get("message").asText())
                .isEqualTo(unknownRelease.getBody().get("message").asText());
    }

    @Test
    void aReleaseOfAnotherProjectOrAnUnknownOneIsNotFound() {
        long otherRelease = create(otherProject, release("WEB R1", "2027-01-04", "2027-02-26"), lead)
                .getBody().get("id").asLong();

        assertThat(createSprint(otherRelease, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), lead).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(createSprint(999_999L, sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), lead).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.POST, "/api/projects/999999/releases/" + otherRelease + "/sprints",
                sprint("Sprint 1", "2027-01-04", "2027-01-15", 30), admin).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(sprints.count()).isZero();
    }

    @Test
    void aSprintAlwaysStartsPlannedInTheReleaseOfTheUrl() {
        long r1 = createR1();
        long otherRelease = create(otherProject, release("WEB R1", "2027-01-04", "2027-02-26"), lead)
                .getBody().get("id").asLong();
        Map<String, Object> body = sprint("Sprint 1", "2027-01-04", "2027-01-15", 30);
        body.put("state", "ACTIVE");
        body.put("releaseId", otherRelease);
        body.put("planningId", otherProject.getPlanning().getId());

        ResponseEntity<JsonNode> created = createSprint(r1, body, lead);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().get("state").asText()).isEqualTo("PLANNED");
        assertThat(created.getBody().get("releaseId").asLong()).isEqualTo(r1);
        assertThat(call(HttpMethod.GET, planningOf(otherProject), null, lead).getBody()
                .get("releases").get(0).get("sprints")).isEmpty();
    }

    @Test
    void refusesAnAnonymousSprint() {
        long r1 = createR1();

        assertThat(http.postForEntity(sprintsOf(project, r1), sprint("Sprint 1", "2027-01-04", "2027-01-15", 30),
                JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
