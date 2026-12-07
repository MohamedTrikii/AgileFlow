package com.agileflow.team;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import com.agileflow.identity.infrastructure.UserRepository;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import com.agileflow.team.infrastructure.TeamRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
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
import org.springframework.security.crypto.password.PasswordEncoder;

/** End-to-end tests for US-03, US-04 and the project roles of US-06 against PostgreSQL + Flyway. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TeamApiIntegrationTest {

    @Autowired
    TestRestTemplate http;

    @Autowired
    TeamRepository teams;

    @Autowired
    UserRepository users;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JwtTokenIssuer issuer;

    AppUser admin;
    AppUser pm;
    AppUser po;
    AppUser lead;
    AppUser dev;

    @BeforeEach
    void seed() {
        teams.deleteAll();
        users.deleteAll();
        String hash = encoder.encode("Sprint-1-demo!");
        admin = users.save(new AppUser("admin@agileflow.io", hash, "Amina Admin", SystemRole.ADMIN));
        pm = users.save(new AppUser("pm@agileflow.io", hash, "Salma PM", SystemRole.OPERATOR));
        po = users.save(new AppUser("po@agileflow.io", hash, "Nour PO", SystemRole.FINANCE));
        lead = users.save(new AppUser("lead@agileflow.io", hash, "Youssef Lead", SystemRole.OPERATOR));
        dev = users.save(new AppUser("dev@agileflow.io", hash, "Karim Dev", SystemRole.OPERATOR));
    }

    private ResponseEntity<JsonNode> exchange(String path, HttpMethod method, Object body, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        if (actor != null) {
            headers.setBearerAuth(issuer.issue(actor).value());
        }
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    @Test
    void onlyAdminCanCreateTeamAndNameMustBeUnique() {
        assertThat(exchange("/api/teams", HttpMethod.POST, Map.of("name", "Core"), pm).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<JsonNode> created =
                exchange("/api/teams", HttpMethod.POST, Map.of("name", "Core Platform"), admin);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().get("name").asText()).isEqualTo("Core Platform");

        ResponseEntity<JsonNode> duplicate =
                exchange("/api/teams", HttpMethod.POST, Map.of("name", "core platform"), admin);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        ResponseEntity<JsonNode> list = exchange("/api/teams", HttpMethod.GET, null, admin);
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(list.getBody()).hasSize(1);
    }

    @Test
    void aUserSeesOnlyTheTeamsTheyBelongTo() {
        Team core = new Team("Core");
        core.addMember(pm, ProjectRole.PROJECT_MANAGER);
        core.addMember(dev, ProjectRole.DEVELOPER);
        teams.saveAndFlush(core);
        Team web = new Team("Web");
        web.addMember(lead, ProjectRole.TEAM_LEAD);
        teams.saveAndFlush(web);

        assertThat(exchange("/api/teams", HttpMethod.GET, null, dev).getBody())
                .extracting(team -> team.get("name").asText())
                .containsExactly("Core");
        assertThat(exchange("/api/teams", HttpMethod.GET, null, admin).getBody())
                .extracting(team -> team.get("name").asText())
                .containsExactly("Core", "Web");
        assertThat(exchange("/api/teams", HttpMethod.GET, null, po).getBody()).isEmpty();
    }

    @Test
    void teamDetailsAndMembersAreRefusedToUsersOutsideTheTeam() {
        Team core = new Team("Core");
        core.addMember(dev, ProjectRole.DEVELOPER);
        long coreId = teams.saveAndFlush(core).getId();
        Team web = new Team("Web");
        web.addMember(lead, ProjectRole.TEAM_LEAD);
        long webId = teams.saveAndFlush(web).getId();

        ResponseEntity<JsonNode> otherTeam = exchange("/api/teams/" + webId, HttpMethod.GET, null, dev);
        assertThat(otherTeam.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(otherTeam.getBody().toString()).doesNotContain("lead@agileflow.io");
        assertThat(exchange("/api/teams/" + webId + "/members", HttpMethod.GET, null, dev).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(exchange("/api/teams/" + coreId, HttpMethod.GET, null, dev).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(exchange("/api/teams/" + coreId + "/members", HttpMethod.GET, null, dev).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(exchange("/api/teams/" + webId + "/members", HttpMethod.GET, null, admin).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(exchange("/api/teams/999999", HttpMethod.GET, null, admin).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void projectManagerAssignsRolesEnforcesUniquenessAndBlocksUnauthorizedUsers() {
        long teamId = exchange("/api/teams", HttpMethod.POST, Map.of("name", "Delivery"), admin)
                .getBody()
                .get("id")
                .asLong();

        // Admin assigns initial Project Manager
        ResponseEntity<JsonNode> addedPm = exchange(
                "/api/teams/" + teamId + "/members",
                HttpMethod.POST,
                Map.of("userId", pm.getId(), "projectRole", "PROJECT_MANAGER"),
                admin);
        assertThat(addedPm.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // PM (with SystemRole.OPERATOR) assigns PO, Team Lead, and Developer
        assertThat(exchange(
                                "/api/teams/" + teamId + "/members",
                                HttpMethod.POST,
                                Map.of("userId", po.getId(), "projectRole", "PRODUCT_OWNER"),
                                pm)
                        .getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(exchange(
                                "/api/teams/" + teamId + "/members",
                                HttpMethod.POST,
                                Map.of("userId", lead.getId(), "projectRole", "TEAM_LEAD"),
                                pm)
                        .getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(exchange(
                                "/api/teams/" + teamId + "/members",
                                HttpMethod.POST,
                                Map.of("userId", dev.getId(), "projectRole", "DEVELOPER"),
                                pm)
                        .getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        // Second Product Owner is rejected with 409
        AppUser extra = users.save(new AppUser("extra@agileflow.io", "hash", "Extra", SystemRole.OPERATOR));
        assertThat(exchange(
                                "/api/teams/" + teamId + "/members",
                                HttpMethod.POST,
                                Map.of("userId", extra.getId(), "projectRole", "PRODUCT_OWNER"),
                                pm)
                        .getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        // Same user twice is rejected with 409
        assertThat(exchange(
                                "/api/teams/" + teamId + "/members",
                                HttpMethod.POST,
                                Map.of("userId", dev.getId(), "projectRole", "DEVELOPER"),
                                pm)
                        .getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        // Developer cannot add, change role or remove
        assertThat(exchange(
                                "/api/teams/" + teamId + "/members",
                                HttpMethod.POST,
                                Map.of("userId", extra.getId(), "projectRole", "DEVELOPER"),
                                dev)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(exchange(
                                "/api/teams/" + teamId + "/members/" + dev.getId() + "/role",
                                HttpMethod.PATCH,
                                Map.of("projectRole", "TEAM_LEAD"),
                                dev)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // PM removes Team Lead then promotes Developer to Team Lead
        assertThat(exchange("/api/teams/" + teamId + "/members/" + lead.getId(), HttpMethod.DELETE, null, pm)
                        .getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        ResponseEntity<JsonNode> promoted = exchange(
                "/api/teams/" + teamId + "/members/" + dev.getId() + "/role",
                HttpMethod.PATCH,
                Map.of("projectRole", "TEAM_LEAD"),
                pm);
        assertThat(promoted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(promoted.getBody().get("projectRole").asText()).isEqualTo("TEAM_LEAD");

        ResponseEntity<JsonNode> detail = exchange("/api/teams/" + teamId, HttpMethod.GET, null, pm);
        assertThat(detail.getBody().get("completeLeadership").asBoolean()).isTrue();
    }

    // --- US-06: the signed-in user's project roles, for the menu ---

    @Test
    void myProjectRolesAreTheDistinctRolesOfAllMyTeamsSorted() {
        Team core = new Team("Core");
        core.addMember(pm, ProjectRole.PROJECT_MANAGER);
        core.addMember(dev, ProjectRole.DEVELOPER);
        teams.saveAndFlush(core);
        Team web = new Team("Web");
        web.addMember(dev, ProjectRole.PROJECT_MANAGER);
        teams.saveAndFlush(web);

        ResponseEntity<JsonNode> mine = exchange("/api/me/project-roles", HttpMethod.GET, null, dev);

        assertThat(mine.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(mine.getBody().get("projectRoles")).extracting(JsonNode::asText)
                .containsExactly("DEVELOPER", "PROJECT_MANAGER");
        assertThat(exchange("/api/me/project-roles", HttpMethod.GET, null, pm).getBody().get("projectRoles"))
                .extracting(JsonNode::asText).containsExactly("PROJECT_MANAGER");
    }

    @Test
    void someoneInNoTeamHasNoProjectRole() {
        ResponseEntity<JsonNode> mine = exchange("/api/me/project-roles", HttpMethod.GET, null, admin);

        assertThat(mine.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(mine.getBody().get("projectRoles")).isEmpty();
    }

    @Test
    void myProjectRolesNeedASignedInUser() {
        assertThat(exchange("/api/me/project-roles", HttpMethod.GET, null, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
