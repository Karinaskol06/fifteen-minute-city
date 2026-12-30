package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fifteenminutecity.config.NominatimProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.web.client.RestClient;

/**
 * Calls the REAL Nominatim once, with the email from .env. Run by hand only: Maven skips it
 * because of its name, and "run all tests" in the IDE skips it because of the condition.
 */
@EnabledIfSystemProperty(named = "real.api", matches = "true")
class NominatimManualCheck {

    @Test
    void findsARealAddressInLublin() throws IOException {
        var properties = new NominatimProperties(
                "https://nominatim.openstreetmap.org", emailFromDotEnv(), Duration.ofSeconds(1));
        var adapter = new NominatimGeocodingAdapter(
                RestClient.builder(), properties, new RequestThrottle(properties, new RealAppTime()));

        var location = adapter.findByAddress("Narutowicza 10, Lublin").orElseThrow();

        System.out.println("Nominatim found: " + location);
        assertThat(location.coordinates().latitude()).isCloseTo(51.25, within(0.1));
        assertThat(location.coordinates().longitude()).isCloseTo(22.57, within(0.1));
        assertThat(location.city()).contains("Lublin");
    }

    /** Spring is not running in this test, so nobody reads .env for us. */
    private static String emailFromDotEnv() throws IOException {
        var env = new Properties();
        try (var reader = Files.newBufferedReader(Path.of(".env"))) {
            env.load(reader);
        }
        return env.getProperty("NOMINATIM_CONTACT_EMAIL");
    }
}
