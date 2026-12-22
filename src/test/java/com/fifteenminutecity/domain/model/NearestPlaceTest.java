package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NearestPlaceTest {

    private static final Place SHOP =
            new Place(Optional.of("Biedronka"), PlaceType.SUPERMARKET, new Coordinates(51.25, 22.57));

    @Test
    void acceptsAPlaceAtTheAddressItself() {
        assertThat(new NearestPlace(SHOP, Duration.ZERO, 0).distanceMeters()).isZero();
    }

    @Test
    void rejectsNegativeTimeAndDistance() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NearestPlace(SHOP, Duration.ofSeconds(-1), 0))
                .withMessageContaining("Travel time");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NearestPlace(SHOP, Duration.ZERO, -1))
                .withMessageContaining("Distance");
    }
}
