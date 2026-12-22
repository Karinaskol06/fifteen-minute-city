package com.fifteenminutecity.domain.model;

import java.time.Duration;
import java.util.Objects;

/** The closest place of a category and how long it takes to get there. */
public record NearestPlace(Place place, Duration travelTime) {

    public NearestPlace {
        Objects.requireNonNull(place, "place");
        Objects.requireNonNull(travelTime, "travelTime");
        if (travelTime.isNegative()) {
            throw new IllegalArgumentException("Travel time must not be negative, got " + travelTime);
        }
    }
}
