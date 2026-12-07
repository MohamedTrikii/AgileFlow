package com.agileflow.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.UserRepository;
import com.agileflow.project.infrastructure.ProjectRepository;
import com.agileflow.team.infrastructure.TeamRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.nimbusds.jwt.SignedJWT;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** POST /api/auth/login against a real PostgreSQL with the Flyway migrations. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthApiIntegrationTest {

    private static final String PASSWORD = "Sprint-1-demo!";

    @Autowired
    TestRestTemplate http;

    @Autowired
    UserRepository users;

    @Autowired
    ProjectRepository projects;

    @Autowired
    TeamRepository teams;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JdbcTemplate jdbc;

    AppUser active;

    @BeforeEach
    void seed() {
        // Projects and teams left by other classes still reference users.
        projects.deleteAll();
        teams.deleteAll();
        users.deleteAll();
        active = users.save(new AppUser("lead@agileflow.io", encoder.encode(PASSWORD), "Mohamed Triki", SystemRole.ADMIN));
        AppUser inactive = new AppUser("gone@agileflow.io", encoder.encode(PASSWORD), "Gone", SystemRole.OPERATOR);
        inactive.deactivate();
        users.save(inactive);
    }

    private ResponseEntity<JsonNode> login(Object body) {
        return http.postForEntity("/api/auth/login", body, JsonNode.class);
    }

    @Test
    void validCredentialsReturnABearerTokenWithUserIdAndRoles() throws Exception {
        ResponseEntity<JsonNode> res = login(Map.of("email", "Lead@AgileFlow.io", "password", PASSWORD));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode body = res.getBody();
        assertThat(body.get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(body.get("expiresIn").asLong()).isEqualTo(15 * 60);
        assertThat(body.get("user").get("email").asText()).isEqualTo("lead@agileflow.io");
        assertThat(body.get("user").get("roles").get(0).asText()).isEqualTo("ADMIN");
        assertThat(body.toString()).doesNotContain("password").doesNotContain("$2a$");

        SignedJWT jwt = SignedJWT.parse(body.get("accessToken").asText());
        assertThat(jwt.getJWTClaimsSet().getSubject()).isEqualTo(String.valueOf(active.getId()));
        assertThat(jwt.getJWTClaimsSet().getStringListClaim("roles")).containsExactly("ADMIN");
    }

    @Test
    void wrongPasswordUnknownEmailAndDeactivatedUserGetTheSame401() {
        ResponseEntity<JsonNode> wrongPassword = login(Map.of("email", "lead@agileflow.io", "password", "nope"));
        ResponseEntity<JsonNode> unknownEmail = login(Map.of("email", "who@agileflow.io", "password", PASSWORD));
        ResponseEntity<JsonNode> deactivated = login(Map.of("email", "gone@agileflow.io", "password", PASSWORD));

        for (ResponseEntity<JsonNode> res : java.util.List.of(wrongPassword, unknownEmail, deactivated)) {
            assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(res.getBody().get("message").asText()).isEqualTo("Invalid email or password");
            assertThat(res.getBody().get("path").asText()).isEqualTo("/api/auth/login");
        }
    }

    @Test
    void missingOrMalformedFieldsReturn400WithFieldErrors() {
        ResponseEntity<JsonNode> res = login(Map.of("email", "not-an-email", "password", ""));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().get("fieldErrors").findValuesAsText("field"))
                .containsExactlyInAnyOrder("email", "password");
    }

    @Test
    void onlyTheBcryptHashIsStored() {
        String stored = jdbc.queryForObject(
                "select password_hash from app_user where email = ?", String.class, "lead@agileflow.io");

        assertThat(stored).startsWith("$2a$12$").doesNotContain(PASSWORD);
    }
}
