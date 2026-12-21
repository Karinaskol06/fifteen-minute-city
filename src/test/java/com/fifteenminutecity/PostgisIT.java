package com.fifteenminutecity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

/**
 * Proves that the database is a working PostGIS and that Flyway ran against it.
 *
 * <p>Same three annotations as {@link HealthEndpointIT}, so Spring reuses the already running
 * application and containers instead of starting a second set.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class PostgisIT {

    @Autowired
    JdbcClient jdbc;

    @Test
    void postgisIsInstalled() {
        String version = jdbc.sql("SELECT PostGIS_Version()").query(String.class).single();

        assertThat(version).startsWith("3.5");
    }

    @Test
    void flywayAppliedTheFirstMigration() {
        // The Docker image enables PostGIS by itself, so the version query above
        // would pass even if Flyway never ran.
        Boolean success = jdbc.sql("SELECT success FROM flyway_schema_history WHERE script = :script")
                .param("script", "V1__enable_postgis.sql")
                .query(Boolean.class)
                .single();

        assertThat(success).isTrue();
    }

    @Test
    void distanceIsMeasuredInMetresOnTheGlobe() {
        // Two points 1 degree of latitude apart. By hand: 40,000 km around the Earth / 360 = 111 km.
        // ST_MakePoint takes longitude first, then latitude.
        Double metres = jdbc.sql("""
                        SELECT ST_Distance(
                            ST_MakePoint(22.0, 51.0)::geography,
                            ST_MakePoint(22.0, 52.0)::geography)
                        """)
                .query(Double.class)
                .single();

        assertThat(metres).isCloseTo(111_000, within(1_000.0));
    }
}
