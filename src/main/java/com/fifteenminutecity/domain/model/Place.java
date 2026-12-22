package com.fifteenminutecity.domain.model;

import java.util.Objects;
import java.util.Optional;

public record Place(Optional<String> name, PlaceType type, Coordinates coordinates) {

    public Place {
        // Many places have no concrete name to display
        name = Objects.requireNonNull(name, "name").filter(text -> !text.isBlank());
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(coordinates, "coordinates");
    }

    public Category category() {
        return type.category();
    }
}
