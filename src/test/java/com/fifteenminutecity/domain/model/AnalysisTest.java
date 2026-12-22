package com.fifteenminutecity.domain.model;

import static com.fifteenminutecity.domain.model.Category.CULTURE;
import static com.fifteenminutecity.domain.model.Category.GROCERIES;
import static com.fifteenminutecity.domain.model.Category.SPORT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AnalysisTest {

    private static final Coordinates LUBLIN = new Coordinates(51.25, 22.57);
    private static final Duration LIMIT = Duration.ofMinutes(15);

    private static Analysis analysis(Duration limit, Map<Category, CategoryResult> results) {
        var location = new GeocodedLocation(
                LUBLIN, "Narutowicza 10, Lublin", Optional.empty(), Optional.of("Lublin"));
        var zone = new ReachableZone(
                List.of(LUBLIN, new Coordinates(51.25, 22.58), new Coordinates(51.26, 22.57), LUBLIN));
        return new Analysis(UUID.randomUUID(), location, TravelMode.WALK, limit, new Score(72), zone, results);
    }

    private static CategoryResult nothingFor(Category category) {
        return new CategoryResult(category, List.of());
    }

    @Test
    void keepsCategoriesInEnumOrderAndCannotBeChanged() {
        Map<Category, CategoryResult> results = new HashMap<>();
        for (Category category : List.of(SPORT, GROCERIES, CULTURE)) {
            results.put(category, nothingFor(category));
        }
        Analysis analysis = analysis(LIMIT, results);

        results.clear();

        assertThat(analysis.results().keySet()).containsExactly(GROCERIES, CULTURE, SPORT);
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> analysis.results().clear());
    }

    @Test
    void rejectsAResultUnderTheWrongKey() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> analysis(LIMIT, Map.of(CULTURE, nothingFor(SPORT))))
                .withMessage("Key CULTURE has a result for SPORT");
    }

    @Test
    void rejectsAPlaceOverTheTimeLimit() {
        Place shop = new Place(Optional.empty(), PlaceType.BAKERY, LUBLIN);
        var result = new CategoryResult(
                GROCERIES, List.of(new NearestPlace(shop, Duration.ofMinutes(16), 1300)));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> analysis(LIMIT, Map.of(GROCERIES, result)))
                .withMessage("Place is PT16M away, over the limit of PT15M");
    }

    @Test
    void rejectsNoCategoriesAndNoTime() {
        assertThatIllegalArgumentException().isThrownBy(() -> analysis(LIMIT, Map.of()));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> analysis(Duration.ZERO, Map.of(SPORT, nothingFor(SPORT))));
    }
}
