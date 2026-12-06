package com.agileflow.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import com.agileflow.identity.infrastructure.UserRepository;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.infrastructure.TeamRepository;
import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.jdbc.core.JdbcTemplate;

/** US-05 end to end against PostgreSQL and the real Flyway migrations. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProjectApiIntegrationTest {

    private static final String PROJECTS = "/api/projects";

    @Autowired
    TestRestTemplate http;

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

    AppUser admin;
    AppUser pm;
    AppUser dev;
    AppUser outsider;
    Team core;

    @BeforeEach
    void seed() {
        projects.deleteAll();
        teams.deleteAll();
        users.deleteAll();
        admin = users.save(new AppUser("admin@agileflow.io", "hash", "Amina Admin", SystemRole.ADMIN));
        pm = users.save(new AppUser("pm@agileflow.io", "hash", "Salma PM", SystemRole.OPERATOR));
        dev = users.save(new AppUser("dev@agileflow.io", "hash", "Karim Dev", SystemRole.OPERATOR));
        outsider = users.save(new AppUser("out@agileflow.io", "hash", "Omar Out", SystemRole.OPERATOR));
        Team team = new Team("Core");
        team.addMember(pm, ProjectRole.PROJECT_MANAGER);
        team.addMember(dev, ProjectRole.DEVELOPER);
        core = teams.saveAndFlush(team);
    }

    /** Projects reference teams: remove them so other test classes can clear teams and users. */
    @AfterEach
    void cleanUp() {
        projects.deleteAll();
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String path, Object body, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(issuer.issue(actor).value());
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private Map<String, Object> body(String key, String start, String end) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", "AgileFlow platform");
        body.put("key", key);
        body.put("startDate", start);
        body.put("endDate", end);
        body.put("teamId", core.getId());
        return body;
    }

    private long create(String key) {
        return call(HttpMethod.POST, PROJECTS, body(key, null, null), admin).getBody().get("id").asLong();
    }

    @Test
    void createReturns201WithTheTeamThePlanningAndTheUpperCaseKey() {
        ResponseEntity<JsonNode> created = call(HttpMethod.POST, PROJECTS, body("agf", "2026-12-01", "2026-12-14"), pm);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode project = created.getBody();
        assertThat(created.getHeaders().getLocation()).hasPath(PROJECTS + "/" + project.get("id").asLong());
        assertThat(project.get("key").asText()).isEqualTo("AGF");
        assertThat(project.get("status").asText()).isEqualTo("PLANNED");
        assertThat(project.get("teamId").asLong()).isEqualTo(core.getId());
        assertThat(project.get("teamName").asText()).isEqualTo("Core");
        assertThat(project.get("planningId").isNumber()).isTrue();
    }

    @Test
    void createAcceptsAnEndDateEqualToTheStartDate() {
        ResponseEntity<JsonNode> created = call(HttpMethod.POST, PROJECTS, body("AGF", "2026-12-01", "2026-12-01"), pm);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void createRejectsAnEndDateBeforeTheStartDateOnTheEndDateField() {
        ResponseEntity<JsonNode> refused = call(HttpMethod.POST, PROJECTS, body("AGF", "2026-12-14", "2026-12-01"), pm);

        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("endDate");
    }

    @Test
    void createRejectsAMissingTeamAndAnUnknownTeam() {
        Map<String, Object> noTeam = body("AGF", null, null);
        noTeam.remove("teamId");
        assertThat(call(HttpMethod.POST, PROJECTS, noTeam, admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        Map<String, Object> unknownTeam = body("AGF", null, null);
        unknownTeam.put("teamId", 999_999);
        assertThat(call(HttpMethod.POST, PROJECTS, unknownTeam, admin).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void createRejectsAKeyAlreadyUsedInAnyCaseWith409OnTheKeyField() {
        create("AGF");

        ResponseEntity<JsonNode> duplicate = call(HttpMethod.POST, PROJECTS, body("agf", null, null), admin);

        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(duplicate.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("key");
    }

    @Test
    void updateChangesTheDetailsButNotTheTeam() {
        long id = create("AGF");
        Map<String, Object> changes = body("AGF2", null, null);
        changes.put("status", "ACTIVE");

        ResponseEntity<JsonNode> updated = call(HttpMethod.PUT, PROJECTS + "/" + id, changes, pm);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().get("key").asText()).isEqualTo("AGF2");
        assertThat(updated.getBody().get("status").asText()).isEqualTo("ACTIVE");

        Team other = teams.saveAndFlush(new Team("Other"));
        changes.put("teamId", other.getId());
        assertThat(call(HttpMethod.PUT, PROJECTS + "/" + id, changes, admin).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void deleteRemovesTheProjectAndItsPlanning() {
        long id = create("AGF");

        assertThat(call(HttpMethod.DELETE, PROJECTS + "/" + id, null, pm).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET, PROJECTS + "/" + id, null, admin).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(jdbc.queryForObject("select count(*) from planning", Long.class)).isZero();
    }

    @Test
    void listFiltersByStatusAndByTextAndStatsCountPerStatus() {
        create("AGF");
        long other = create("WEB");
        Map<String, Object> active = body("WEB", null, null);
        active.put("status", "ACTIVE");
        call(HttpMethod.PUT, PROJECTS + "/" + other, active, admin);

        assertThat(call(HttpMethod.GET, PROJECTS + "?status=ACTIVE", null, admin).getBody()).hasSize(1);
        assertThat(call(HttpMethod.GET, PROJECTS + "?search=web", null, admin).getBody()).hasSize(1);
        assertThat(call(HttpMethod.GET, PROJECTS + "?search=_", null, admin).getBody()).isEmpty();

        JsonNode stats = call(HttpMethod.GET, PROJECTS + "/stats", null, admin).getBody();
        assertThat(stats.get("total").asLong()).isEqualTo(2);
        assertThat(stats.get("byStatus").get("ACTIVE").asLong()).isEqualTo(1);
        assertThat(stats.get("byStatus").get("ARCHIVED").asLong()).isZero();
    }

    @Test
    void aTeamMemberWhoIsNotItsProjectManagerCannotCreateEditOrDelete() {
        assertThat(call(HttpMethod.POST, PROJECTS, body("AGF", null, null), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        long id = create("AGF");
        assertThat(call(HttpMethod.PUT, PROJECTS + "/" + id, body("AGF", null, null), dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.DELETE, PROJECTS + "/" + id, null, dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> seen = call(HttpMethod.GET, PROJECTS + "/" + id, null, dev);
        assertThat(seen.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(seen.getBody().get("canManage").asBoolean()).isFalse();
    }

    @Test
    void someoneOutsideTheTeamCannotSeeItsProjectsByIdListOrStats() {
        long id = create("AGF");

        assertThat(call(HttpMethod.GET, PROJECTS + "/" + id, null, outsider).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, PROJECTS, null, outsider).getBody()).isEmpty();
        assertThat(call(HttpMethod.GET, PROJECTS + "/stats", null, outsider).getBody().get("total").asLong())
                .isZero();
        assertThat(call(HttpMethod.GET, PROJECTS, null, dev).getBody()).hasSize(1);
    }

    @Test
    void rejectsASearchTextLongerThan100Characters() {
        ResponseEntity<JsonNode> refused = call(HttpMethod.GET, PROJECTS + "?search=" + "a".repeat(101), null, admin);

        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(refused.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("search");
    }

    @Test
    void refusesAnAnonymousCall() {
        assertThat(http.getForEntity(PROJECTS, JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
