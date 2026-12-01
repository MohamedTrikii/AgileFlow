package com.agileflow.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.TestcontainersConfiguration;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtProperties;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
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
import org.springframework.test.util.ReflectionTestUtils;

/** Which requests get through, and with which token. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityIntegrationTest {

    /** A protected path with no controller: 404 proves the request passed security, 401 that it did not. */
    private static final String PROTECTED = "/api/protected-probe";

    @Autowired
    TestRestTemplate http;

    @Autowired
    JwtTokenIssuer issuer;

    @Autowired
    JwtProperties properties;

    private static AppUser user() {
        AppUser user = new AppUser("lead@agileflow.io", "hash", "Mohamed Triki", SystemRole.ADMIN);
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    private ResponseEntity<String> get(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return http.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }

    @Test
    void requestWithoutTokenGetsJson401WithBearerChallenge() {
        ResponseEntity<String> res = get(PROTECTED, null);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(res.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE)).startsWith("Bearer");
        assertThat(res.getBody()).contains("\"status\":401").contains("Authentication required");
    }

    @Test
    void validTokenIsAccepted() {
        String token = issuer.issue(user()).value();

        assertThat(get(PROTECTED, token).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtTokenIssuer pastIssuer = new JwtTokenIssuer(
                new JwtProperties(properties.secret(), Duration.ofMinutes(5), properties.issuer()),
                Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC));

        assertThat(get(PROTECTED, pastIssuer.issue(user()).value()).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtTokenIssuer forger = new JwtTokenIssuer(
                new JwtProperties("a-completely-different-secret-0123456789", Duration.ofMinutes(5), properties.issuer()),
                Clock.systemUTC());

        assertThat(get(PROTECTED, forger.issue(user()).value()).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenFromAnotherIssuerIsRejected() {
        JwtTokenIssuer other = new JwtTokenIssuer(
                new JwtProperties(properties.secret(), Duration.ofMinutes(5), "someone-else"), Clock.systemUTC());

        assertThat(get(PROTECTED, other.issue(user()).value()).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void healthAndApiDocsStayPublic() {
        assertThat(get("/actuator/health", null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get("/v3/api-docs", null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get("/swagger-ui/index.html", null).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void securityHeadersAreSent() {
        HttpHeaders headers = get("/actuator/health", null).getHeaders();

        assertThat(headers.getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(headers.getFirst("X-Frame-Options")).isEqualTo("DENY");
    }
}
