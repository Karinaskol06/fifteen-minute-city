package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fifteenminutecity.config.NominatimProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.web.client.RestClient;

/**
 * Calls the REAL Nominatim once. Run by hand only: the name does not end with Test or IT,
 * so Maven never picks it up by itself.
 */
@EnabledIfEnvironmentVariable(named = "NOMINATIM_CONTACT_EMAIL", matches = ".+@.+")
class NominatimManualCheck {

    @Test
    void findsARealAddressInLublin() {
        var adapter = new NominatimGeocodingAdapter(
                RestClient.builder(),
                new NominatimProperties(
                        "https://nominatim.openstreetmap.org", System.getenv("NOMINATIM_CONTACT_EMAIL")));

        var location = adapter.findByAddress("Narutowicza 10, Lublin").orElseThrow();

        System.out.println("Nominatim found: " + location);
        assertThat(location.coordinates().latitude()).isCloseTo(51.25, within(0.1));
        assertThat(location.coordinates().longitude()).isCloseTo(22.57, within(0.1));
        assertThat(location.city()).contains("Lublin");
    }
}
