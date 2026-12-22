package com.fifteenminutecity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CategoryResultTest {

    private static final Place SHOP =
            new Place(Optional.of("Biedronka"), PlaceType.SUPERMARKET, new Coordinates(51.25, 22.57));

    @Test
    void reachedTakesTheCategoryFromThePlace() {
        CategoryResult result = CategoryResult.reached(SHOP, Duration.ofMinutes(4));

        assertThat(result.isReached()).isTrue();
        assertThat(result.category()).isEqualTo(Category.GROCERIES);
        assertThat(result.nearest()).contains(new NearestPlace(SHOP, Duration.ofMinutes(4)));
    }

    @Test
    void notReachedHasNoPlace() {
        CategoryResult result = CategoryResult.notReached(Category.CULTURE);

        assertThat(result.isReached()).isFalse();
        assertThat(result.nearest()).isEmpty();
    }

    @Test
    void rejectsAPlaceFromAnotherCategory() {
        var shop = Optional.of(new NearestPlace(SHOP, Duration.ofMinutes(4)));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CategoryResult(Category.CULTURE, shop))
                .withMessage("Result for CULTURE got a place from GROCERIES");
    }

    @Test
    void rejectsNegativeTravelTime() {
        assertThat(new NearestPlace(SHOP, Duration.ZERO).travelTime()).isZero();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NearestPlace(SHOP, Duration.ofSeconds(-1)));
    }
}
