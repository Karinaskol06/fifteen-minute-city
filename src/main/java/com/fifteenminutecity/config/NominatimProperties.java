package com.fifteenminutecity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The {@code nominatim} section of application.yml. */
@ConfigurationProperties("nominatim")
public record NominatimProperties(String baseUrl, String contactEmail) {

    public NominatimProperties {
        // Fail at startup, not at the first search
        if (contactEmail == null || !contactEmail.contains("@")) {
            throw new IllegalArgumentException("Set NOMINATIM_CONTACT_EMAIL to your email, for example in .env");
        }
    }
}
