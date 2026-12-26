package com.fifteenminutecity.application;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.CategoryResult;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.TravelMode;
import com.fifteenminutecity.domain.port.GeocodingPort;
import com.fifteenminutecity.domain.port.PlacesPort;
import com.fifteenminutecity.domain.port.RoutingPort;
import java.time.Duration;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Finds what is close to an address. Knows only the ports, not who answers behind them. */
@Service
public class AnalyzeAddressService {

    // Fixed for now, the user will choose them from Stage 4
    static final TravelMode MODE = TravelMode.WALK;
    static final Duration TIME_LIMIT = Duration.ofMinutes(15);

    // openrouteservice walks 5 km/h, so 1250 m in 15 minutes. Streets are never shorter
    // than a straight line, so a place outside this circle is always too far
    static final int RADIUS_METERS = 1250;

    private final GeocodingPort geocoding;
    private final PlacesPort places;
    private final RoutingPort routing;

    public AnalyzeAddressService(GeocodingPort geocoding, PlacesPort places, RoutingPort routing) {
        this.geocoding = geocoding;
        this.places = places;
        this.routing = routing;
    }

    /** Empty when the address was not found. */
    public Optional<AddressPreview> preview(String address) {
        return geocoding.findByAddress(address).map(this::previewAround);
    }

    private AddressPreview previewAround(GeocodedLocation location) {
        Coordinates start = location.coordinates();
        List<Place> nearby = places.findNearby(start, RADIUS_METERS, EnumSet.allOf(Category.class));
        List<NearestPlace> measured = routing.measure(start, MODE, nearby);

        Map<Category, CategoryResult> results = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            results.put(category, CategoryResult.closestOf(category, measured, TIME_LIMIT));
        }
        return new AddressPreview(location, MODE, TIME_LIMIT, results);
    }
}
