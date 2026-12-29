package com.fifteenminutecity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.PlaceType;
import com.fifteenminutecity.domain.model.ReachableZone;
import com.fifteenminutecity.domain.model.TravelMode;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import com.fifteenminutecity.domain.port.GeocodingPort;
import com.fifteenminutecity.domain.port.PlacesPort;
import com.fifteenminutecity.domain.port.RoutingPort;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pattern proof for Adapter: the real service works with hand-written fake adapters.
 * No network, no JSON, no Spring.
 */
class AnalyzeAddressServiceTest {

    private static final String ADDRESS = "ul. Narutowicza 10, Lublin";
    private static final GeocodedLocation FOUND = new GeocodedLocation(
            new Coordinates(51.2465, 22.5603), "10, Narutowicza, Lublin", Optional.empty(), Optional.of("Lublin"));

    private static final Place FAR_SHOP = place("Far shop", PlaceType.SUPERMARKET, 51.2500);
    private static final Place NEAR_SHOP = place("Near shop", PlaceType.CONVENIENCE_STORE, 51.2470);
    private static final Place PARK = place("Park", PlaceType.PARK, 51.2486);
    private static final Place LIBRARY = place("Library", PlaceType.LIBRARY, 51.2550);

    private static final NearestPlace FAR_SHOP_9_MIN = new NearestPlace(FAR_SHOP, Duration.ofMinutes(9), 750);
    private static final NearestPlace NEAR_SHOP_2_MIN = new NearestPlace(NEAR_SHOP, Duration.ofMinutes(2), 160);
    private static final NearestPlace PARK_15_MIN = new NearestPlace(PARK, Duration.ofMinutes(15), 1250);
    private static final NearestPlace LIBRARY_16_MIN = new NearestPlace(LIBRARY, Duration.ofMinutes(16), 1330);

    private final FakeMap map = new FakeMap();
    private final FakeStreets streets = new FakeStreets();
    private final AnalyzeAddressService service = new AnalyzeAddressService(new FakeAddresses(), map, streets);

    @Test
    void closestPlacesOfEachCategoryComeFirst() {
        var results = service.preview(ADDRESS).orElseThrow().results();

        assertThat(results.get(Category.GROCERIES).nearest()).containsExactly(NEAR_SHOP_2_MIN, FAR_SHOP_9_MIN);
    }

    @Test
    void exactlyFifteenMinutesIsInAndSixteenIsOut() {
        var results = service.preview(ADDRESS).orElseThrow().results();

        assertThat(results.get(Category.GREEN_SPACE).nearest()).containsExactly(PARK_15_MIN);
        assertThat(results.get(Category.CULTURE).isReached()).isFalse();
    }

    @Test
    void everyCategoryIsInTheAnswerEvenWithNothingNearby() {
        map.places = List.of();

        var preview = service.preview(ADDRESS).orElseThrow();

        assertThat(preview.results()).containsOnlyKeys(Category.values());
        assertThat(preview.results().values()).noneMatch(result -> result.isReached());
    }

    @Test
    void searchesAndWalksFromTheFoundAddress() {
        var preview = service.preview(ADDRESS).orElseThrow();

        assertThat(preview.location()).isEqualTo(FOUND);
        assertThat(map.center).isEqualTo(FOUND.coordinates());
        assertThat(map.radiusMeters).isEqualTo(1250);
        assertThat(map.categories).containsExactlyInAnyOrder(Category.values());
        assertThat(streets.start).isEqualTo(FOUND.coordinates());
        assertThat(streets.mode).isEqualTo(TravelMode.WALK);
    }

    @Test
    void unknownAddressIsEmptyAndNobodyElseIsAsked() {
        assertThat(service.preview("Atlantis 1")).isEmpty();

        assertThat(map.center).isNull();
        assertThat(streets.start).isNull();
    }

    /** An empty preview would tell the user that there are no shops nearby. */
    @Test
    void failedSearchIsNotAnEmptyPreview() {
        PlacesPort brokenMap = (center, radius, categories) -> {
            throw new ExternalServiceException("Overpass", new RuntimeException("504"));
        };
        var serviceWithBrokenMap = new AnalyzeAddressService(new FakeAddresses(), brokenMap, streets);

        assertThatExceptionOfType(ExternalServiceException.class)
                .isThrownBy(() -> serviceWithBrokenMap.preview(ADDRESS));
    }

    private static Place place(String name, PlaceType type, double latitude) {
        return new Place(Optional.of(name), type, new Coordinates(latitude, 22.5603));
    }

    // ---- Fake adapters. The service can't tell them from the real ones ----

    /** Instead of Nominatim: knows one address. */
    private static class FakeAddresses implements GeocodingPort {
        @Override
        public Optional<GeocodedLocation> findByAddress(String address) {
            return address.equals(ADDRESS) ? Optional.of(FOUND) : Optional.empty();
        }
    }

    /** Instead of Overpass: always finds the same places, and remembers what it was asked. */
    private static class FakeMap implements PlacesPort {
        List<Place> places = List.of(FAR_SHOP, PARK, NEAR_SHOP, LIBRARY);
        Coordinates center;
        int radiusMeters;
        Set<Category> categories;

        @Override
        public List<Place> findNearby(Coordinates center, int radiusMeters, Set<Category> categories) {
            this.center = center;
            this.radiusMeters = radiusMeters;
            this.categories = categories;
            return places;
        }
    }

    /** Instead of openrouteservice: knows the way to four places. */
    private static class FakeStreets implements RoutingPort {
        private static final Map<Place, NearestPlace> WAYS = Map.of(
                FAR_SHOP, FAR_SHOP_9_MIN, NEAR_SHOP, NEAR_SHOP_2_MIN, PARK, PARK_15_MIN, LIBRARY, LIBRARY_16_MIN);
        Coordinates start;
        TravelMode mode;

        @Override
        public List<NearestPlace> measure(Coordinates start, TravelMode mode, List<Place> places) {
            this.start = start;
            this.mode = mode;
            return places.stream().map(WAYS::get).toList();
        }

        @Override
        public ReachableZone findReachableZone(Coordinates start, TravelMode mode, Duration timeLimit) {
            throw new UnsupportedOperationException("The preview has no zone");
        }
    }
}
