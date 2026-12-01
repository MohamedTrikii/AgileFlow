package com.agileflow.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Real gateway on a random port, in front of a tiny JDK HTTP server standing in for the backend. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "agileflow.security.jwt.secret=" + GatewayIntegrationTest.SECRET,
            "agileflow.cors.allowed-origins=http://localhost:4200",
            "agileflow.rate-limit.login-per-minute=3",
            "agileflow.rate-limit.api-per-minute=1000"
        })
class GatewayIntegrationTest {

    static final String SECRET = "test-secret-of-at-least-32-bytes-long!!";
    private static final String FRONT = "http://localhost:4200";

    private static final AtomicInteger BACKEND_CALLS = new AtomicInteger();
    private static final Map<String, String> LAST_HEADERS = new ConcurrentHashMap<>();
    private static final HttpServer BACKEND = startBackend();

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        registry.add("BACKEND_URL", () -> "http://localhost:" + BACKEND.getAddress().getPort());
    }

    @AfterAll
    static void stopBackend() {
        BACKEND.stop(0);
    }

    @BeforeEach
    void reset() {
        BACKEND_CALLS.set(0);
        LAST_HEADERS.clear();
    }

    // --- 1, 3, 4: routing and public paths ---

    @Test
    void forwardsAnApiCallWithAValidTokenAndItsAuthorizationHeader() {
        String token = token(SECRET, "agileflow", Instant.now().plusSeconds(600));

        client.get().uri("/api/projects").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("{\"from\":\"backend\",\"path\":\"/api/projects\"}");

        assertThat(BACKEND_CALLS).hasValue(1);
        assertThat(LAST_HEADERS.get("authorization")).isEqualTo("Bearer " + token);
    }

    @Test
    void forwardsTheLoginWithoutToken() {
        client.post().uri("/api/auth/login").header("X-Forwarded-For", "10.9.9.1")
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange()
                .expectStatus().isOk();

        assertThat(BACKEND_CALLS).hasValue(1);
    }

    @Test
    void keepsApiDocsAndHealthPublic() {
        client.get().uri("/v3/api-docs").exchange().expectStatus().isOk();
        client.get().uri("/actuator/health").exchange().expectStatus().isOk();
    }

    // --- 2: token check at the edge ---

    @Test
    void refusesAMissingTokenWithoutCallingTheBackend() {
        client.get().uri("/api/projects")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("WWW-Authenticate", "Bearer")
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.message").isEqualTo("Authentication required")
                .jsonPath("$.path").isEqualTo("/api/projects")
                .jsonPath("$.fieldErrors").isEmpty();

        assertThat(BACKEND_CALLS).hasValue(0);
    }

    @Test
    void refusesExpiredTamperedAndForeignTokens() {
        List<String> badTokens = List.of(
                token(SECRET, "agileflow", Instant.now().minusSeconds(600)),
                token("another-secret-of-at-least-32-bytes-long", "agileflow", Instant.now().plusSeconds(600)),
                token(SECRET, "someone-else", Instant.now().plusSeconds(600)),
                "not-a-jwt");

        for (String bad : badTokens) {
            client.get().uri("/api/projects").header(HttpHeaders.AUTHORIZATION, "Bearer " + bad)
                    .exchange()
                    .expectStatus().isUnauthorized()
                    .expectBody().jsonPath("$.status").isEqualTo(401);
        }
        assertThat(BACKEND_CALLS).hasValue(0);
    }

    // --- 5, 6: CORS owned by the gateway ---

    @Test
    void answersThePreflightOfTheFrontend() {
        client.options().uri("/api/projects")
                .header(HttpHeaders.ORIGIN, FRONT)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT);

        assertThat(BACKEND_CALLS).hasValue(0);
    }

    @Test
    void refusesThePreflightOfAnotherOrigin() {
        client.options().uri("/api/projects")
                .header(HttpHeaders.ORIGIN, "https://evil.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void addsOneCorsHeaderAndDoesNotForwardTheOrigin() {
        String token = token(SECRET, "agileflow", Instant.now().plusSeconds(600));

        client.get().uri("/api/projects").header(HttpHeaders.ORIGIN, FRONT)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().values(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, v -> assertThat(v).containsExactly(FRONT));

        assertThat(LAST_HEADERS).doesNotContainKey("origin");
    }

    // --- 7: rate limit on the login ---

    @Test
    void limitsLoginsPerClient() {
        for (int i = 0; i < 3; i++) {
            login("10.0.0.7").expectStatus().isOk();
        }

        login("10.0.0.7")
                .expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS)
                .expectHeader().exists(HttpHeaders.RETRY_AFTER)
                .expectBody()
                .jsonPath("$.status").isEqualTo(429)
                .jsonPath("$.message").isEqualTo("Too many requests, try again later");
        login("10.0.0.8").expectStatus().isOk();
        assertThat(BACKEND_CALLS).hasValue(4);
    }

    // --- 9: errors of the gateway itself ---

    @Test
    void answersAnUnknownPathWithAnApiError404() {
        String token = token(SECRET, "agileflow", Instant.now().plusSeconds(600));

        client.get().uri("/nothing-here").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.error").isEqualTo("Not Found")
                .jsonPath("$.message").isEqualTo("No API resource at this path")
                .jsonPath("$.path").isEqualTo("/nothing-here")
                .jsonPath("$.fieldErrors").isEmpty();
    }

    private WebTestClient.ResponseSpec login(String clientAddress) {
        return client.post().uri("/api/auth/login").header("X-Forwarded-For", clientAddress)
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange();
    }

    static String token(String secret, String issuer, Instant expiresAt) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("1")
                .claim("roles", List.of("ADMIN"))
                .issueTime(Date.from(expiresAt.minus(Duration.ofHours(1))))
                .expirationTime(Date.from(expiresAt))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
        return jwt.serialize();
    }

    private static HttpServer startBackend() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                BACKEND_CALLS.incrementAndGet();
                exchange.getRequestHeaders().forEach((name, values) ->
                        LAST_HEADERS.put(name.toLowerCase(), String.join(",", values)));
                byte[] body = ("{\"from\":\"backend\",\"path\":\"" + exchange.getRequestURI().getPath() + "\"}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
