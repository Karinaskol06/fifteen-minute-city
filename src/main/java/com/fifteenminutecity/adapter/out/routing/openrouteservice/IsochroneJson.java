package com.fifteenminutecity.adapter.out.routing.openrouteservice;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Isochrone: the area reachable within a time limit. Points are [longitude, latitude]. */
final class IsochroneJson {

    /** What we send. The range is in seconds when the type is "time". */
    record Request(
            List<List<Double>> locations, List<Long> range, @JsonProperty("range_type") String rangeType) {}

    /** What we get: GeoJSON, a standard format for shapes on a map. */
    record Response(List<Feature> features) {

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

    record Feature(Geometry geometry) {}

    /** Rings, each ring is a list of points, each point is a list of two numbers. */
    record Geometry(List<List<List<Double>>> coordinates) {}

    private IsochroneJson() {}
}
