package com.fifteenminutecity.adapter.out.places.overpass;

import com.fifteenminutecity.domain.model.PlaceType;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Dictionary: which OpenStreetMap tag means which of our place types. */
final class OsmTags {

    record Tag(String key, String value, PlaceType type) {}

    // The first match wins. A bus stop is often tagged as a platform too, so platform is last
    // From smaller Overpass categories to our larger ones
    static final List<Tag> ALL = List.of(
            new Tag("shop", "supermarket", PlaceType.SUPERMARKET),
            new Tag("shop", "convenience", PlaceType.CONVENIENCE_STORE),
            new Tag("shop", "bakery", PlaceType.BAKERY),
            new Tag("amenity", "marketplace", PlaceType.MARKETPLACE),
            new Tag("amenity", "pharmacy", PlaceType.PHARMACY),
            new Tag("amenity", "clinic", PlaceType.CLINIC),
            new Tag("amenity", "doctors", PlaceType.DOCTORS),
            new Tag("amenity", "school", PlaceType.SCHOOL),
            new Tag("amenity", "kindergarten", PlaceType.KINDERGARTEN),
            new Tag("amenity", "cafe", PlaceType.CAFE),
            new Tag("amenity", "restaurant", PlaceType.RESTAURANT),
            new Tag("amenity", "library", PlaceType.LIBRARY),
            new Tag("amenity", "cinema", PlaceType.CINEMA),
            new Tag("amenity", "theatre", PlaceType.THEATRE),
            new Tag("leisure", "park", PlaceType.PARK),
            new Tag("leisure", "playground", PlaceType.PLAYGROUND),
            new Tag("leisure", "sports_centre", PlaceType.SPORTS_CENTRE),
            new Tag("leisure", "fitness_centre", PlaceType.FITNESS_CENTRE),
            new Tag("leisure", "swimming_pool", PlaceType.SWIMMING_POOL),
            new Tag("railway", "station", PlaceType.TRAIN_STATION),
            // A small station, "przystanek osobowy"
            new Tag("railway", "halt", PlaceType.TRAIN_STATION),
            new Tag("railway", "tram_stop", PlaceType.TRAM_STOP),
            new Tag("highway", "bus_stop", PlaceType.BUS_STOP),
            new Tag("public_transport", "platform", PlaceType.PLATFORM));

    private OsmTags() {}

    /** Empty when we have no place type for these tags. */
    static Optional<PlaceType> toPlaceType(Map<String, String> tags) {
        return ALL.stream()
                .filter(tag -> tag.value().equals(tags.get(tag.key())))
                .map(Tag::type)
                .findFirst();
    }
}
