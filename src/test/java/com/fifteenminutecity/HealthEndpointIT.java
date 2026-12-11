package com.fifteenminutecity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

/**
 * Starts the whole application against real PostGIS and Redis containers,
 * and calls it over HTTP (like a browser or a load balancer)
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class HealthEndpointIT {

    /** Only the parts of the actuator JSON we check; unknown fields are ignored. */
    record Health(String status, Map<String, Component> components) {}

    record Component(String status) {}

    @LocalServerPort
    int port;

    RestClient http;

    @BeforeEach
    void setUp() {
        http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void healthIsUpWithDatabaseAndRedisReachable() {
        ResponseEntity<Health> response = http.get().uri("/actuator/health").retrieve().toEntity(Health.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Health health = response.getBody();
        assertThat(health).isNotNull();
        assertThat(health.status()).isEqualTo("UP");
        assertThat(health.components()).containsKeys("db", "redis");
        assertThat(health.components().get("db").status()).isEqualTo("UP");
        assertThat(health.components().get("redis").status()).isEqualTo("UP");
    }

    @Test
    void openApiDocumentIsServed() {
        // springdoc is the one main dependency Spring Boot does not manage; this proves
        // the pinned version actually works with Boot 4.2 instead of failing at first request.
        String body = http.get().uri("/v3/api-docs").retrieve().body(String.class);

        assertThat(body).contains("\"openapi\"");
    }

    @Test
    void endpointsNotExposedStayClosed() {
        int status = http.get().uri("/actuator/env")
                .exchange((request, resp) -> resp.getStatusCode().value());

        // /actuator/env would print every property, including secrets read from the environment.
        assertThat(status).isEqualTo(404);
    }
}
