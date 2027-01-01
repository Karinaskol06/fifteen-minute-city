package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CoordinatesTest {

    @Test
    void keepsLatitudeAndLongitudeInTheRightOrder() {
        Coordinates lublin = new Coordinates(51.25, 22.57);

        assertThat(lublin.latitude()).isEqualTo(51.25);
        assertThat(lublin.longitude()).isEqualTo(22.57);
    }

    /** The Earth's radius is 6371 km, so one degree is 2 x pi x 6371 / 360 = 111.195 km. */
    @ParameterizedTest
    @CsvSource({
        "51, 22,  52, 22,  111195", // One degree to the north
        "0, 22,   0, 23,   111195", // One degree to the east on the equator
        "60, 22,  60, 23,  55597",  // At 60 degrees it is only half as long
        "51, 22,  51, 22,  0"
    })
    void measuresInAStraightLine(double lat1, double lon1, double lat2, double lon2, double meters) {
        var from = new Coordinates(lat1, lon1);
        var to = new Coordinates(lat2, lon2);

        assertThat(from.metersTo(to)).isCloseTo(meters, within(2.0));
        assertThat(to.metersTo(from)).isCloseTo(meters, within(2.0));
    }

    @ParameterizedTest
    @CsvSource({"90, 180", "-90, -180", "0, 0"})
    void acceptsTheLimits(double latitude, double longitude) {
        assertThat(new Coordinates(latitude, longitude).latitude()).isEqualTo(latitude);
    }

    @ParameterizedTest
    @ValueSource(doubles = {91, -90.0001, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsImpossibleLatitude(double latitude) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Coordinates(latitude, 22.57))
                .withMessageContaining("Latitude")
                .withMessageContaining(String.valueOf(latitude));
    }

    @ParameterizedTest
    @ValueSource(doubles = {181, -180.0001, Double.NaN, Double.NEGATIVE_INFINITY})
    void rejectsImpossibleLongitude(double longitude) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Coordinates(51.25, longitude))
                .withMessageContaining("Longitude")
                .withMessageContaining(String.valueOf(longitude));
    }
}
