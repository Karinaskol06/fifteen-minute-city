package com.fifteenminutecity.adapter.in.web;

import com.fifteenminutecity.application.AddressPreview;
import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.CategoryResult;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.PlaceType;
import com.fifteenminutecity.domain.model.TravelMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The JSON we show to the outside. Separate from the domain, so changing one doesn't break the other. */
record PreviewResponse(
        String address,
        String district,
        String city,
        double latitude,
        double longitude,
        TravelMode mode,
        long minutes,
        Map<Category, List<NearbyPlace>> categories,
        String attribution) {

    // Both licences ask for it wherever their data is shown
    private static final String ATTRIBUTION = "© OpenStreetMap contributors, © openrouteservice.org by HeiGIT";

    /** The name is null when the map has none. */
    // Same as NearestPlace in domain, but used by the controller code, not service
    // Not a Java object, but text and numbers for JSON format
    record NearbyPlace(
            String name, PlaceType type, long travelSeconds, int distanceMeters, double latitude, double longitude) {

        static NearbyPlace from(NearestPlace found) {
            var place = found.place();
            return new NearbyPlace(
                    place.name().orElse(null),
                    place.type(),
                    found.travelTime().toSeconds(),
                    found.distanceMeters(),
                    place.coordinates().latitude(),
                    place.coordinates().longitude());
        }
    }

    static PreviewResponse from(AddressPreview preview) {
        // Takes the finished AddressPreview
        var location = preview.location();
        // EnumMap keeps the order of the enum
        Map<Category, List<NearbyPlace>> categories = new EnumMap<>(Category.class);
        // Goes through the categories
        for (CategoryResult result : preview.results().values()) {
            categories.put(
                    result.category(),
                    // Turns every NearestPlace into NearbyPlace
                    result.nearest().stream().map(NearbyPlace::from).toList());
        }
        // Adds attribution text
        return new PreviewResponse(
                location.displayName(),
                location.district().orElse(null),
                location.city().orElse(null),
                location.coordinates().latitude(),
                location.coordinates().longitude(),
                preview.mode(),
                preview.timeLimit().toMinutes(),
                categories,
                ATTRIBUTION);
    }
}
