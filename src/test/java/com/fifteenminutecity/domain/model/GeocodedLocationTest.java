package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class GeocodedLocationTest {

    private static final Coordinates LUBLIN = new Coordinates(51.25, 22.57);
    private static final String ADDRESS = "Narutowicza 10, Lublin";

    @Test
    void keepsDistrictAndCity() {
        var location = new GeocodedLocation(LUBLIN, ADDRESS, Optional.of("Śródmieście"), Optional.of("Lublin"));

        assertThat(location.district()).contains("Śródmieście");
        assertThat(location.city()).contains("Lublin");
    }

    @Test
    void treatsBlankDistrictAndCityAsMissing() {
        var location = new GeocodedLocation(LUBLIN, ADDRESS, Optional.of(" "), Optional.of(""));

        assertThat(location.district()).isEmpty();
        assertThat(location.city()).isEmpty();
    }

    @Test
    void rejectsBlankDisplayName() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new GeocodedLocation(LUBLIN, " ", Optional.empty(), Optional.empty()));
    }

    @Test
    void rejectsNullAndNamesTheField() {
        assertThatNullPointerException()
                .isThrownBy(() -> new GeocodedLocation(LUBLIN, ADDRESS, null, Optional.empty()))
                .withMessage("district");
    }
}
