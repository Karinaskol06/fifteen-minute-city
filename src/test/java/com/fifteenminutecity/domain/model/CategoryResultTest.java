package com.fifteenminutecity.domain.model;

import static com.fifteenminutecity.domain.model.Category.CULTURE;
import static com.fifteenminutecity.domain.model.Category.GROCERIES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class CategoryResultTest {

    private static final Duration LIMIT = Duration.ofMinutes(15);

    private static NearestPlace shop(int minutes, int meters) {
        return place(PlaceType.SUPERMARKET, minutes, meters);
    }

    private static NearestPlace place(PlaceType type, int minutes, int meters) {
        Place place = new Place(Optional.empty(), type, new Coordinates(51.25, 22.57));
        return new NearestPlace(place, Duration.ofMinutes(minutes), meters);
    }

    @Test
    void sortsByTimeThenByDistance() {
        NearestPlace far = shop(9, 750);
        NearestPlace near = shop(4, 330);
        NearestPlace sameTimeButLonger = shop(4, 350);

        CategoryResult result =
                CategoryResult.closestOf(GROCERIES, List.of(far, sameTimeButLonger, near), LIMIT);

        assertThat(result.nearest()).containsExactly(near, sameTimeButLonger, far);
    }

    @Test
    void keepsOnlyTheFiveClosest() {
        // 7 shops, 7 to 1 minutes away
        List<NearestPlace> shops = IntStream.rangeClosed(1, 7).mapToObj(i -> shop(8 - i, 100)).toList();

        CategoryResult result = CategoryResult.closestOf(GROCERIES, shops, LIMIT);

        assertThat(result.nearest())
                .extracting(found -> found.travelTime().toMinutes())
                .containsExactly(1L, 2L, 3L, 4L, 5L);
    }

    @Test
    void placeExactlyAtTheLimitStillCounts() {
        CategoryResult result = CategoryResult.closestOf(GROCERIES, List.of(shop(15, 1200), shop(16, 1300)), LIMIT);

        assertThat(result.nearest()).containsExactly(shop(15, 1200));
    }

    @Test
    void ignoresOtherCategories() {
        List<NearestPlace> measured = List.of(shop(4, 330), place(PlaceType.PARK, 2, 150));

        assertThat(CategoryResult.closestOf(GROCERIES, measured, LIMIT).nearest()).containsExactly(shop(4, 330));
        assertThat(CategoryResult.closestOf(CULTURE, measured, LIMIT).isReached()).isFalse();
    }

    @Test
    void constructorRejectsWrongLists() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CategoryResult(CULTURE, List.of(shop(4, 330))))
                .withMessage("Result for CULTURE got a place from GROCERIES");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CategoryResult(GROCERIES, List.of(shop(9, 750), shop(4, 330))))
                .withMessageContaining("sorted");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CategoryResult(GROCERIES, List.of(
                        shop(1, 1), shop(2, 2), shop(3, 3), shop(4, 4), shop(5, 5), shop(6, 6))))
                .withMessageContaining("got 6");
    }
}
