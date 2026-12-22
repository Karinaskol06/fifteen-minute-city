package com.fifteenminutecity.domain.model;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * The answer for one category. Place and travel time sit together in {@link NearestPlace},
 * so a result can never have one without the other.
 */
public record CategoryResult(Category category, Optional<NearestPlace> nearest) {

    public CategoryResult {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(nearest, "nearest");
        if (nearest.isPresent() && nearest.get().place().category() != category) {
            throw new IllegalArgumentException(
                    "Result for " + category + " got a place from " + nearest.get().place().category());
        }
    }

    public static CategoryResult reached(Place place, Duration travelTime) {
        return new CategoryResult(place.category(), Optional.of(new NearestPlace(place, travelTime)));
    }

    public static CategoryResult notReached(Category category) {
        return new CategoryResult(category, Optional.empty());
    }

    public boolean isReached() {
        return nearest.isPresent();
    }
}
