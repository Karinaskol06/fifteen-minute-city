package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class PlaceTest {

    private static final Coordinates SOMEWHERE = new Coordinates(51.25, 22.57);

    @Test
    void treatsBlankNameAsMissing() {
        assertThat(new Place(Optional.of(" "), PlaceType.PLAYGROUND, SOMEWHERE).name()).isEmpty();
        assertThat(new Place(Optional.of("Biedronka"), PlaceType.SUPERMARKET, SOMEWHERE).name()).contains("Biedronka");
    }

    @Test
    void rejectsMissingType() {
        assertThatNullPointerException()
                .isThrownBy(() -> new Place(Optional.empty(), null, SOMEWHERE))
                .withMessage("type");
    }

    @Test
    void placeWithoutANameStillKnowsWhatItIs() {
        Place playground = new Place(Optional.empty(), PlaceType.PLAYGROUND, SOMEWHERE);

        assertThat(playground.type()).isEqualTo(PlaceType.PLAYGROUND);
        assertThat(playground.category()).isEqualTo(Category.GREEN_SPACE);
    }

    @Test
    void everyCategoryHasAtLeastOneType() {
        assertThat(PlaceType.values()).extracting(PlaceType::category).contains(Category.values());
    }
}
