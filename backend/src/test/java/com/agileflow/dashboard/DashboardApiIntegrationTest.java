package com.agileflow.dashboard;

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
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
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

/**
 * The dashboard (US-23) end to end against PostgreSQL. The sprint is placed around the real day (UTC) so that the
 * server's clock needs no stand-in: it started three days ago and lasts ten days.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DashboardApiIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneOffset.UTC);
    private static final LocalDate START = TODAY.minusDays(3);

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

    AppUser dev;
    AppUser outsider;
    Project project;
    Sprint sprint;
    WorkItem feature;
    WorkItem five;
    WorkItem three;
    WorkItem two;
    WorkItem task;

    @BeforeEach
    void seed() {
        cleanUp();
        teams.deleteAll();
        users.deleteAll();
        AppUser lead = users.save(new AppUser("lead@agileflow.io", "hash", "Lina Lead", SystemRole.OPERATOR));
        dev = users.save(new AppUser("dev@agileflow.io", "hash", "Karim Dev", SystemRole.OPERATOR));
        outsider = users.save(new AppUser("out@agileflow.io", "hash", "Omar Out", SystemRole.OPERATOR));
        Team team = new Team("Core");
        team.addMember(lead, ProjectRole.TEAM_LEAD);
        team.addMember(dev, ProjectRole.DEVELOPER);
        team = teams.saveAndFlush(team);
        project = projects.saveAndFlush(new Project(team, details("AGF")));
        Release release = releases.save(new Release(project.getPlanning(), "R1 Foundations", TODAY.minusDays(20),
                TODAY.plusDays(60)));
        sprint = sprints.saveAndFlush(new Sprint(release,
                new SprintDetails("Sprint 1", null, START, START.plusDays(9), 30)));
        WorkItem epic = workItems.save(new WorkItem(project, WorkItemType.EPIC, null, WorkItemContent.of("Epic", null, Priority.MUST)));
        feature = workItems.save(new WorkItem(project, WorkItemType.FEATURE, epic, WorkItemContent.of("Feature", null, Priority.MUST)));
        five = planned("Plan a sprint", 5, 0);
        three = planned("Log in", 3, 1);
        two = planned("Log out", 2, 2);
        task = workItems.saveAndFlush(new WorkItem(project, WorkItemType.TASK, five,
                new WorkItemContent("Write the migration", null, Priority.MUST, null, null, BigDecimal.ONE)));
        jdbc.update("update sprint set state = 'ACTIVE' where id = ?", sprint.getId());
        jdbc.update("update work_item set state = 'IN_PROGRESS' where id in (?, ?)", five.getId(), task.getId());
        jdbc.update("update work_item set state = 'DONE', done_at = ? where id = ?",
                Timestamp.from(START.plusDays(1).atTime(12, 0).toInstant(ZoneOffset.UTC)), three.getId());
    }

    @AfterEach
    void cleanUp() {
        workItems.deleteAllInBatch();
        projects.deleteAllInBatch();
    }

    private static ProjectDetails details(String key) {
        return new ProjectDetails("Project " + key, key, null, null, TODAY.minusDays(30), TODAY.plusDays(150));
    }

    private WorkItem planned(String title, int points, int rank) {
        WorkItem story = new WorkItem(project, WorkItemType.USER_STORY, feature,
                new WorkItemContent(title, null, Priority.MUST, points, "Criteria", null));
        story.placeLast(rank);
        story.markReady();
        story.planIn(sprint.getId());
        return workItems.saveAndFlush(story);
    }

    ResponseEntity<JsonNode> get(String path, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(issuer.issue(actor).value());
        return http.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
    }

    String path() {
        return "/api/projects/" + project.getId() + "/dashboard";
    }

    JsonNode dashboard() {
        ResponseEntity<JsonNode> response = get(path(), dev);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    static List<String> remaining(JsonNode dashboard) {
        List<String> values = new ArrayList<>();
        dashboard.get("burndown").forEach(day -> values.add(day.get("remaining").asText()));
        return values;
    }

    @Test
    void theActiveSprintsProgressAndBurndownForToday() {
        JsonNode dashboard = dashboard();

        assertThat(dashboard.get("today").asText()).isEqualTo(TODAY.toString());
        assertThat(dashboard.get("sprint").get("name").asText()).isEqualTo("Sprint 1");
        JsonNode progress = dashboard.get("progress");
        assertThat(progress.get("donePoints").asInt()).isEqualTo(3);
        assertThat(progress.get("totalPoints").asInt()).isEqualTo(10);
        assertThat(progress.get("doneStories").asInt()).isEqualTo(1);
        assertThat(progress.get("totalStories").asInt()).isEqualTo(3);
        assertThat(remaining(dashboard))
                .containsExactly("10", "7", "7", "7", "null", "null", "null", "null", "null", "null");
        assertThat(dashboard.get("burndown").get(0).get("ideal").asDouble()).isEqualTo(10.0);
        assertThat(dashboard.get("burndown").get(9).get("ideal").asDouble()).isZero();
    }

    @Test
    void itsStoriesAndTasksArePerColumnAndNothingIsLateBeforeTheEnd() {
        JsonNode dashboard = dashboard();

        JsonNode byState = dashboard.get("byState");
        assertThat(byState.get("TO_DO").asInt()).isEqualTo(1);
        assertThat(byState.get("IN_PROGRESS").asInt()).isEqualTo(2);
        assertThat(byState.get("IN_REVIEW").asInt()).isZero();
        assertThat(byState.get("DONE").asInt()).isEqualTo(1);
        assertThat(dashboard.get("lateItems").asInt()).isZero();
    }

    @Test
    void afterTheEndDateWhatIsNotDoneIsLate() {
        jdbc.update("update sprint set start_date = ?, end_date = ? where id = ?",
                TODAY.minusDays(12), TODAY.minusDays(3), sprint.getId());

        assertThat(dashboard().get("lateItems").asInt()).isEqualTo(3);
    }

    @Test
    void withoutAnActiveSprintTheLastClosedOneIsShown() {
        jdbc.update("update sprint set state = 'CLOSED' where id = ?", sprint.getId());

        JsonNode dashboard = dashboard();

        assertThat(dashboard.get("sprint").get("name").asText()).isEqualTo("Sprint 1");
        assertThat(dashboard.get("sprint").get("state").asText()).isEqualTo("CLOSED");
    }

    @Test
    void beforeAnySprintStartsTheDashboardIsEmpty() {
        jdbc.update("update sprint set state = 'PLANNED' where id = ?", sprint.getId());

        JsonNode dashboard = dashboard();

        assertThat(dashboard.get("sprint").isNull()).isTrue();
        assertThat(dashboard.get("burndown")).isEmpty();
        assertThat(dashboard.get("progress").get("totalPoints").asInt()).isZero();
        assertThat(dashboard.get("byState").get("TO_DO").asInt()).isZero();
        assertThat(dashboard.get("lateItems").asInt()).isZero();
    }

    // --- Step 6: security ---

    @Test
    void onlyTheTeamSeesTheDashboard() {
        assertThat(get(path(), outsider).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/projects/999999/dashboard", dev).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(http.exchange(path(), HttpMethod.GET, HttpEntity.EMPTY, JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void anotherProjectsSprintNeverShowsHere() {
        Project other = projects.saveAndFlush(new Project(project.getTeam(), details("WEB")));

        JsonNode dashboard = get("/api/projects/" + other.getId() + "/dashboard", dev).getBody();

        assertThat(dashboard.get("sprint").isNull()).isTrue();
        assertThat(dashboard.get("progress").get("totalPoints").asInt()).isZero();
    }
}
