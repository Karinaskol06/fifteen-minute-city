package com.fifteenminutecity.application;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.CategoryResult;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.port.GeocodingPort;
import com.fifteenminutecity.domain.port.PlacesPort;
import com.fifteenminutecity.domain.port.RoutingPort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Finds what is close to an address. Knows only the ports, not who answers behind them. */
@Service
public class AnalyzeAddressService {

    static final int MAX_CANDIDATES = 100;

    private final GeocodingPort geocoding;
    private final PlacesPort places;
    private final RoutingPort routing;

    public AnalyzeAddressService(GeocodingPort geocoding, PlacesPort places, RoutingPort routing) {
        this.geocoding = geocoding;
        this.places = places;
        this.routing = routing;
    }

    /** Empty when the address was not found. */
    public Optional<AddressPreview> preview(AnalysisRequest request) {
        return geocoding.findByAddress(request.address())
                .map(location -> previewAround(location, request));
    }

    private AddressPreview previewAround(GeocodedLocation location, AnalysisRequest request) {
        Coordinates start = location.coordinates();
        // Paces inside the approximate circle, limiting their amount
        List<Place> nearby = places.findNearby(start, radiusMeters(request), request.categories());
        // candidates() shortens list (for each category sorts by straight-line distance)
        // ORS measures walking time + distance along real streets for all places
        List<NearestPlace> measured = routing.measure(start, request.mode(),
                candidates(start, nearby, request));

        Map<Category, CategoryResult> results = new EnumMap<>(Category.class);
        for (Category category : request.categories()) {
            // closestOf() takes one category, removes everything over the time limit,
            // sorts by time and keeps the first 5
            results.put(category, CategoryResult.closestOf(category, measured, request.timeLimit()));
        }
        return new AddressPreview(location, request.mode(), request.timeLimit(), results);
    }

    /**
     * How far the user can get at most, for example 1250 m in 15 minutes on foot. 
     */
    private static int radiusMeters(AnalysisRequest request) {
        // The highest speeds ORS uses
        int metersPerHour = switch (request.mode()) {
            case WALK -> 5_000;
            case BIKE -> 18_000;
        };
        // Rounded up, so a place right at the edge is not lost
        return Math.ceilDiv(metersPerHour * (int) request.timeLimit().toMinutes(), 60);
    }

    private static List<Place> candidates(Coordinates start, List<Place> nearby, AnalysisRequest request) {
        List<Place> candidates = new ArrayList<>();
        for (Category category : request.categories()) {
            nearby.stream()
                    .filter(place -> place.category() == category)
                    .sorted(Comparator.comparingDouble(place -> start.metersTo(place.coordinates())))
                    .limit(MAX_CANDIDATES)
                    .forEach(candidates::add);
        }
        return candidates;
    }
}
