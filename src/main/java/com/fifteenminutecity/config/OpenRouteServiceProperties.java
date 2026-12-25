package com.fifteenminutecity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The {@code openrouteservice} section of application.yml. */
@ConfigurationProperties("openrouteservice")
public record OpenRouteServiceProperties(String baseUrl, String apiKey) {

    public OpenRouteServiceProperties {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("Set ORS_API_KEY to your openrouteservice key, for example in .env");
        }
    }

    /** A record prints all its fields, so the key could end up in a log. */
    @Override
    public String toString() {
        return "OpenRouteServiceProperties[baseUrl=" + baseUrl + ", apiKey=hidden]";
    }
}
