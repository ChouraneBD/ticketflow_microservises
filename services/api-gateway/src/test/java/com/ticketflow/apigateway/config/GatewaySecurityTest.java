package com.ticketflow.apigateway.config;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
@ActiveProfiles("standalone")
class GatewaySecurityTest {

    @Autowired
    ApplicationContext context;

    WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        this.webTestClient = WebTestClient.bindToApplicationContext(context)
                .apply(springSecurity())
                .configureClient()
                .build();
    }

    @Test
    void permitsPublicHealthEndpoint() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void rejectsUnauthenticatedProfileAccess() {
        webTestClient.get()
                .uri("/api/v1/me")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void forbidsClientRoleFromCreatingEvents() {
        webTestClient.mutateWith(mockJwt().jwt(jwt ->
                        jwt.claim("realm_access", Map.of("roles", List.of("CLIENT")))))
                .post()
                .uri("/api/v1/events")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Unauthorized Event\"}")
                .exchange()
                .expectStatus().isForbidden();
    }
}