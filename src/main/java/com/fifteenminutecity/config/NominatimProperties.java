package com.fifteenminutecity.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The {@code nominatim} section of application.yml. */
@ConfigurationProperties("nominatim")
public record NominatimProperties(String baseUrl, String contactEmail, Duration minInterval) {

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);

    public NominatimProperties {
        // Fail at startup, not at the first search
        if (contactEmail == null || !contactEmail.contains("@")) {
            throw new IllegalArgumentException("Set NOMINATIM_CONTACT_EMAIL to your email, for example in .env");
        }
        // Faster than this can get the app banned
        if (minInterval == null || minInterval.compareTo(ONE_SECOND) < 0) {
            throw new IllegalArgumentException("nominatim.min-interval must be at least 1s, got " + minInterval);
        }
    }
}
