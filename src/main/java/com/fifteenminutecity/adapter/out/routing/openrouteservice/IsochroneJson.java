package com.fifteenminutecity.adapter.out.routing.openrouteservice;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Isochrone: the area reachable within a time limit. Points are [longitude, latitude]. */
final class IsochroneJson {

    /** What we send */
    record Request(
            // Nested list represents a list of starts, each is 2 dots
            List<List<Double>> locations,
            // How long to walk
            List<Long> range,
            // Range is in seconds
            @JsonProperty("range_type") String rangeType) {}

    /** What we get: GeoJSON, a standard format for shapes on a map. */
    // We get a full answer: a list of zones
    record Response(List<Feature> features) {

        // Can we safely open all the layers (they aren't empty)
        boolean hasOutline() {
            return features != null
                    && !features.isEmpty()
                    && features.getFirst().geometry() != null
                    && features.getFirst().geometry().coordinates() != null
                    && !features.getFirst().geometry().coordinates().isEmpty();
        }

        /** The first ring is the outer border. The next ones, if any, are holes inside it. */
        List<List<Double>> outline() {
            return features.getFirst().geometry().coordinates().getFirst();
        }
    }

    // One zone
    record Feature(Geometry geometry) {}

    // A shape of that zone
    record Geometry(List<List<List<Double>>> coordinates) {}

    private IsochroneJson() {}
}
