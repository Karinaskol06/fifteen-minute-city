package com.fifteenminutecity.domain.model;

import java.time.Duration;
import java.util.Objects;

/** A place with the way to it: how long it takes and how far it is. */
public record NearestPlace(Place place, Duration travelTime, int distanceMeters) {

    public NearestPlace {
        Objects.requireNonNull(place, "place");
        Objects.requireNonNull(travelTime, "travelTime");
        if (travelTime.isNegative()) {
            throw new IllegalArgumentException("Travel time must not be negative, got " + travelTime);
        }
        if (distanceMeters < 0) {
            throw new IllegalArgumentException("Distance must not be negative, got " + distanceMeters);
        }
    }
}
