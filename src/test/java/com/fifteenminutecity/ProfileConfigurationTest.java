package com.fifteenminutecity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlProcessor.MatchStatus;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

/**
 * Fast check of the rules written in application.yml.
 * Reads the YAML file as plain data, one document per profile.
 */
class ProfileConfigurationTest {

    private static Properties documentFor(String profile) {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        yaml.setDocumentMatchers(properties -> {
            String active = properties.getProperty("spring.config.activate.on-profile");
            boolean matches = profile == null ? active == null : profile.equals(active);
            return matches
                    ? MatchStatus.FOUND
                    : MatchStatus.NOT_FOUND;
        });
        return yaml.getObject();
    }

    @Test
    void sharedConfigExposesOnlyHealthAndInfo() {
        Properties shared = documentFor(null);

        List<String> exposed = List.of(shared.getProperty("management.endpoints.web.exposure.include").split(",\\s*"));

        assertThat(exposed).containsExactlyInAnyOrder("health", "info");
        assertThat(shared.getProperty("management.endpoint.health.show-details")).isEqualTo("never");
        assertThat(shared.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
    }

    @Test
    void testProfileHasNoHardCodedDatabaseOrRedisAddress() {
        Properties test = documentFor("test");

        assertThat(test.stringPropertyNames())
                .noneMatch(key -> key.startsWith("spring.datasource."))
                .noneMatch(key -> key.startsWith("spring.data.redis."));
    }

    @Test
    void testProfileCannotCallTheRealApis() {
        Properties test = documentFor("test");

        assertThat(test.getProperty("nominatim.base-url")).startsWith("http://localhost");
        assertThat(test.getProperty("overpass.base-url")).startsWith("http://localhost");
        assertThat(test.getProperty("openrouteservice.base-url")).startsWith("http://localhost");
    }

    @Test
    void openRouteServiceKeyComesOnlyFromTheEnvironment() {
        assertThat(documentFor(null).getProperty("openrouteservice.api-key")).isEqualTo("${ORS_API_KEY:}");
    }

    @Test
    void localProfileReadsDatabasePasswordFromEnvironment() {
        Properties local = documentFor("local");

        assertThat(local.getProperty("spring.datasource.password")).startsWith("${DB_PASSWORD");
        assertThat(local.getProperty("spring.datasource.url")).startsWith("jdbc:postgresql://");
    }
}
