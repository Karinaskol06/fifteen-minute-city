package com.fifteenminutecity.adapter.out.routing.openrouteservice;

import com.fifteenminutecity.config.OpenRouteServiceProperties;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.ReachableZone;
import com.fifteenminutecity.domain.model.TravelMode;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import com.fifteenminutecity.domain.port.RoutingPort;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Adapter: converts openrouteservice JSON into {@link ReachableZone} and {@link NearestPlace}. */
@Component
class OpenRouteServiceAdapter implements RoutingPort {

    private final RestClient http;

    OpenRouteServiceAdapter(RestClient.Builder builder, OpenRouteServiceProperties properties) {
        this.http = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, properties.apiKey())
                .build();
    }

    @Override
    public ReachableZone findReachableZone(Coordinates start, TravelMode mode, Duration timeLimit) {
        var request = new IsochroneJson.Request(
                List.of(toLonLat(start)),
                List.of(timeLimit.toSeconds()),
                "time");

        // Sending a request to API (ORS) with all parameters
        var response = send("/v2/isochrones/", mode, request, IsochroneJson.Response.class);

        if (!response.hasOutline()) {
            throw unusable(new IllegalStateException("No outline in the answer"));
        }
        try {
            return new ReachableZone(response.outline().stream()
                    .map(OpenRouteServiceAdapter::fromLonLat)
                    .toList());
        } catch (IllegalArgumentException e) {
            // Our own domain rules refused it, for example the outline is not closed
            throw unusable(e);
        }
    }

    @Override
    public List<NearestPlace> measure(Coordinates start, TravelMode mode, List<Place> places) {
        if (places.isEmpty()) {
            return List.of();
        }
        // Point 0 is the start, the places are points 1, 2, 3...
        List<List<Double>> points = new ArrayList<>();
        points.add(toLonLat(start));
        places.forEach(place -> points.add(toLonLat(place.coordinates())));
        List<String> placeNumbers =
                IntStream.rangeClosed(1, places.size()) // Includes the last num
                        .mapToObj(String::valueOf) // Each number becomes text (API req)
                        .toList();
        var request = new MatrixJson.Request(
                points,
                List.of("0"), placeNumbers,
                List.of("duration", "distance")
        );

        var response = send("/v2/matrix/", mode, request, MatrixJson.Response.class);

        if (!response.hasOneRowOf(places.size())) {
            throw unusable(new IllegalStateException("Expected " + places.size() + " times and distances"));
        }
        List<Double> seconds = response.durations().getFirst();
        List<Double> meters = response.distances().getFirst();
        List<NearestPlace> measured = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            // Null: there is no way to this place, so we leave it out
            if (seconds.get(i) != null && meters.get(i) != null) {
                // Joining each place with its time
                measured.add(new NearestPlace(
                        places.get(i),
                        Duration.ofSeconds(Math.round(seconds.get(i))),
                        (int) Math.round(meters.get(i))));
            }
        }
        return measured;
    }

    private <T> T send(String path, TravelMode mode, Object request, Class<T> answerType) {
        try {
            T answer = http.post()
                    .uri(path + profileOf(mode))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(answerType);
            if (answer == null) {
                throw new RestClientException("Empty body");
            }
            return answer;
        } catch (RestClientException e) {
            throw unusable(e);
        }
    }

    /** No default on purpose: a new travel mode will not compile until it gets a profile. */
    private static String profileOf(TravelMode mode) {
        return switch (mode) {
            case WALK -> "foot-walking";
            case BIKE -> "cycling-regular";
        };
    }

    // openrouteservice puts longitude first, our domain puts latitude first.
    // These two methods are the only place where the order changes
    private static List<Double> toLonLat(Coordinates point) {
        return List.of(point.longitude(), point.latitude());
    }

    private static Coordinates fromLonLat(List<Double> point) {
        return new Coordinates(point.get(1), point.get(0));
    }

    private static ExternalServiceException unusable(Exception cause) {
        return new ExternalServiceException("openrouteservice", cause);
    }
}
