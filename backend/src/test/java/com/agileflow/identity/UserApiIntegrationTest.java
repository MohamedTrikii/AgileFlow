package com.agileflow.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import com.agileflow.identity.infrastructure.UserRepository;
import com.agileflow.project.infrastructure.ProjectRepository;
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

/** End-to-end tests for US-02 user administration endpoints against PostgreSQL. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserApiIntegrationTest {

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
    JwtTokenIssuer issuer;

    AppUser admin;
    AppUser operator;

    @BeforeEach
    void seed() {
        // Projects and teams left by other classes still reference users.
        projects.deleteAll();
        teams.deleteAll();
        users.deleteAll();
        admin = users.save(new AppUser("admin@agileflow.io", encoder.encode(PASSWORD), "Amina Admin", SystemRole.ADMIN));
        operator = users.save(
                new AppUser("dev@agileflow.io", encoder.encode(PASSWORD), "Dev Operator", SystemRole.OPERATOR));
    }

    private ResponseEntity<JsonNode> exchange(String path, HttpMethod method, Object body, AppUser actor) {
        HttpHeaders headers = new HttpHeaders();
        if (actor != null) {
            headers.setBearerAuth(issuer.issue(actor).value());
        }
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    @Test
    void unauthenticatedAndNonAdminCallsAreRefused() {
        assertThat(exchange("/api/users", HttpMethod.GET, null, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange("/api/users", HttpMethod.GET, null, operator).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(exchange(
                                "/api/users",
                                HttpMethod.POST,
                                Map.of(
                                        "email", "new@agileflow.io",
                                        "password", PASSWORD,
                                        "fullName", "New User",
                                        "role", "FINANCE"),
                                operator)
                        .getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminCanCreateEditDeactivateAndReactivateUsers() {
        ResponseEntity<JsonNode> created = exchange(
                "/api/users",
                HttpMethod.POST,
                Map.of(
                        "email", "Finance.User@AgileFlow.io",
                        "password", PASSWORD,
                        "fullName", "Finance User",
                        "role", "FINANCE"),
                admin);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long userId = created.getBody().get("id").asLong();
        assertThat(created.getBody().get("email").asText()).isEqualTo("finance.user@agileflow.io");
        assertThat(created.getBody().get("role").asText()).isEqualTo("FINANCE");
        assertThat(created.getBody().get("active").asBoolean()).isTrue();
        assertThat(created.getBody().toString()).doesNotContain("password");

        ResponseEntity<JsonNode> duplicate = exchange(
                "/api/users",
                HttpMethod.POST,
                Map.of(
                        "email", "finance.user@agileflow.io",
                        "password", PASSWORD,
                        "fullName", "Duplicate",
                        "role", "OPERATOR"),
                admin);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        ResponseEntity<JsonNode> updated = exchange(
                "/api/users/" + userId,
                HttpMethod.PUT,
                Map.of("email", "finance.lead@agileflow.io", "fullName", "Finance Lead", "role", "OPERATOR"),
                admin);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().get("role").asText()).isEqualTo("OPERATOR");
        assertThat(updated.getBody().get("fullName").asText()).isEqualTo("Finance Lead");

        ResponseEntity<JsonNode> deactivated =
                exchange("/api/users/" + userId + "/deactivate", HttpMethod.PATCH, null, admin);
        assertThat(deactivated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(deactivated.getBody().get("active").asBoolean()).isFalse();

        ResponseEntity<JsonNode> loginAttempt = http.postForEntity(
                "/api/auth/login", Map.of("email", "finance.lead@agileflow.io", "password", PASSWORD), JsonNode.class);
        assertThat(loginAttempt.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<JsonNode> reactivated =
                exchange("/api/users/" + userId + "/activate", HttpMethod.PATCH, null, admin);
        assertThat(reactivated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reactivated.getBody().get("active").asBoolean()).isTrue();
    }

    @Test
    void invalidPayloadReturns400WithFieldErrors() {
        ResponseEntity<JsonNode> res = exchange(
                "/api/users",
                HttpMethod.POST,
                Map.of("email", "bad-email", "password", "123", "fullName", "", "role", "OPERATOR"),
                admin);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().get("fieldErrors").findValuesAsText("field"))
                .containsExactlyInAnyOrder("email", "password", "fullName");
    }
}
