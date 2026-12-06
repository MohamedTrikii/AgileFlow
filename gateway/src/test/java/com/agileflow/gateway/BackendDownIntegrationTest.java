package com.agileflow.gateway;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Criterion 10: an unreachable backend answers 503 as an ApiError, without internal details. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "agileflow.security.jwt.secret=" + GatewayIntegrationTest.SECRET)
class BackendDownIntegrationTest {

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        registry.add("BACKEND_URL", () -> "http://localhost:" + freePort());
    }

    @Test
    void answers503WhenTheBackendIsDown() {
        String token = GatewayIntegrationTest.token(
                GatewayIntegrationTest.SECRET, "agileflow", Instant.now().plusSeconds(600));

        client.get().uri("/api/projects").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.error").isEqualTo("Service Unavailable")
                .jsonPath("$.message").isEqualTo("The service is temporarily unavailable")
                .jsonPath("$.path").isEqualTo("/api/projects")
                .jsonPath("$.exception").doesNotExist()
                .jsonPath("$.trace").doesNotExist();
    }

    /** A port nobody listens on: the socket is closed right after the OS hands it out. */
    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
