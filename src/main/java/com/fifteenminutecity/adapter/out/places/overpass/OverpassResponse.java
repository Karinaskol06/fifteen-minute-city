package com.fifteenminutecity.adapter.out.places.overpass;

import com.fifteenminutecity.domain.model.Coordinates;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The answer, as Overpass sends it. Fields we don't need are left out. */
record OverpassResponse(List<Element> elements, String remark) {

    /** Overpass reports a failed query with status 200 and a remark, not with an error status. */
    boolean failed() {
        return elements == null || (remark != null && remark.contains("runtime error"));
    }

    /** One thing on the map. A point has lat and lon, an area (a park, a building) has a center. */
    record Element(Double lat, Double lon, Center center, Map<String, String> tags) {

        Element {
            tags = tags == null ? Map.of() : tags;
        }

        Optional<Coordinates> coordinates() {
            if (center != null) {
                return Optional.of(new Coordinates(center.lat(), center.lon()));
            }
            if (lat != null && lon != null) {
                return Optional.of(new Coordinates(lat, lon));
            }
            return Optional.empty();
        }
    }

    record Center(double lat, double lon) {}
}
