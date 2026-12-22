package com.fifteenminutecity;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * PostGIS and Redis for integration tests, one container each per Spring test context.
 *
 * <p>{@code @ServiceConnection} makes Spring read the JDBC URL, user, password and the Redis
 * host/port from the running containers, so no address is written in {@code application.yml}.
 * Import it with {@code @Import(TestcontainersConfiguration.class)}.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final String POSTGIS_IMAGE = "postgis/postgis:17-3.5";
    static final String REDIS_IMAGE = "redis:7.4-alpine";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgis() {
        // postgis/postgis is a drop-in Postgres image, but Testcontainers only trusts images
        // named "postgres"; asCompatibleSubstituteFor tells it this one is fine.
        DockerImageName image = DockerImageName.parse(POSTGIS_IMAGE).asCompatibleSubstituteFor("postgres");
        return new PostgreSQLContainer(image);
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return new GenericContainer<>(DockerImageName.parse(REDIS_IMAGE)).withExposedPorts(6379);
    }
}
