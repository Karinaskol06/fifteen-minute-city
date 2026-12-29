package com.fifteenminutecity.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The {@code overpass} section of application.yml. */
@ConfigurationProperties("overpass")
public record OverpassProperties(String baseUrl, Duration readTimeout) {}
