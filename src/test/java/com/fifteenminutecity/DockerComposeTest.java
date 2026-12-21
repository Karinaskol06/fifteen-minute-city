package com.fifteenminutecity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.FileSystemResource;

/** Keeps local development and the tests on the same database and Redis versions. */
class DockerComposeTest {

    @Test
    void localContainersUseTheSameImagesAsTheTests() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new FileSystemResource("docker-compose.yml"));
        Properties compose = yaml.getObject();

        assertThat(compose.getProperty("services.postgis.image")).isEqualTo(TestcontainersConfiguration.POSTGIS_IMAGE);
        assertThat(compose.getProperty("services.redis.image")).isEqualTo(TestcontainersConfiguration.REDIS_IMAGE);
    }
}
