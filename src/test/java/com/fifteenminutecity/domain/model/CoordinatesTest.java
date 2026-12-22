package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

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
