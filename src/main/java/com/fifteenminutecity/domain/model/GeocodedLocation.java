package com.fifteenminutecity.domain.model;

import java.util.Objects;
import java.util.Optional;

/** An address found on the map. Villages often have no district, so it may be missing. */
public record GeocodedLocation(
        Coordinates coordinates, String displayName, Optional<String> district, Optional<String> city) {

    public GeocodedLocation {
        Objects.requireNonNull(coordinates, "coordinates");
        Objects.requireNonNull(displayName, "displayName");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("Display name must not be blank");
        }
        // If city/district is blank, field becomes Optional.empty()
        district = Objects.requireNonNull(district, "district").filter(text -> !text.isBlank());
        city = Objects.requireNonNull(city, "city").filter(text -> !text.isBlank());
    }
}
