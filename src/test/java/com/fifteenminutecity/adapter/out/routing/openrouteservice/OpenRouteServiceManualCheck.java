package com.fifteenminutecity.adapter.out.routing.openrouteservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.fifteenminutecity.config.OpenRouteServiceProperties;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.PlaceType;
import com.fifteenminutecity.domain.model.TravelMode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

/**
 * Sends 6 requests to the REAL openrouteservice, with the key from .env. Run by hand only.
 * Good answers are saved as recordings for OpenRouteServiceAdapterTest.
 */
@EnabledIfSystemProperty(named = "real.api", matches = "true")
class OpenRouteServiceManualCheck {

    private static final String BASE_URL = "https://api.heigit.org/openrouteservice";
    private static final Path RECORDINGS = Path.of("src/test/resources/wiremock/openrouteservice");

    private static final Coordinates NARUTOWICZA_10 = new Coordinates(51.2465, 22.5603);
    private static final Place PARK = place("Ogród Saski", 51.2486, 22.5479);
    private static final Place CASTLE_SQUARE = place("Near Lublin Castle", 51.2505, 22.5722);
    // More than 2 km from any path, so openrouteservice can't move it to one. The sea has ferry routes
    private static final Place LAKE = place("Middle of a lake", 54.712, 17.385);

    /** File name for the next answer. */
    private String recording;

    @Test
    void walkingAndCyclingWork() throws IOException {
        var properties = new OpenRouteServiceProperties(BASE_URL, keyFromDotEnv());
        // The same as in the app, with nothing between the adapter and the network
        var plainAdapter = new OpenRouteServiceAdapter(RestClient.builder(), properties);
        // bufferContent: otherwise reading the answer in record() would leave nothing for the adapter
        var adapter = new OpenRouteServiceAdapter(
                RestClient.builder().bufferContent((uri, method) -> true).requestInterceptor(this::record),
                properties);

        // assertAll runs every line, even when an earlier one fails
        assertAll(
                () -> checkZone(plainAdapter, "zone as in the app", TravelMode.WALK),
                () -> checkZone(adapter, "zone-walk", TravelMode.WALK),
                () -> checkZone(adapter, "zone-bike", TravelMode.BIKE),
                () -> checkTimes(adapter, "times-walk", TravelMode.WALK, List.of(PARK, CASTLE_SQUARE), 2),
                () -> checkTimes(adapter, "times-bike", TravelMode.BIKE, List.of(PARK, CASTLE_SQUARE), 2),
                // One place without a way to it must not spoil the others
                () -> checkTimes(adapter, "times-unreachable", TravelMode.WALK, List.of(PARK, LAKE), 1));
    }

    private void checkZone(OpenRouteServiceAdapter adapter, String name, TravelMode mode) {
        recording = name;
        var outline = adapter.findReachableZone(NARUTOWICZA_10, mode, Duration.ofMinutes(15)).outline();
        System.out.println("  " + name + ": outline of " + outline.size() + " points");
        assertThat(outline).allMatch(point -> point.latitude() > 51.1 && point.latitude() < 51.4);
    }

    private void checkTimes(
            OpenRouteServiceAdapter adapter, String name, TravelMode mode, List<Place> places, int expected) {
        recording = name;
        var measured = adapter.measure(NARUTOWICZA_10, mode, places);
        measured.forEach(found -> System.out.println("  " + found.place().name().orElseThrow() + ": "
                + found.travelTime().toSeconds() + " s, " + found.distanceMeters() + " m"));
        assertThat(measured).as(name).hasSize(expected);
    }

    /** Stands between the adapter and the network: prints and saves the answer on its way back. */
    private ClientHttpResponse record(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        ClientHttpResponse response = execution.execute(request, body);
        String answer = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
        int status = response.getStatusCode().value();
        System.out.println(recording + ": " + status + " " + answer.substring(0, Math.min(200, answer.length())));
        if (status == 200) {
            Files.createDirectories(RECORDINGS);
            Files.writeString(RECORDINGS.resolve(recording + ".json"), answer);
        }
        return response;
    }

    private static Place place(String name, double latitude, double longitude) {
        return new Place(Optional.of(name), PlaceType.PARK, new Coordinates(latitude, longitude));
    }

    private static String keyFromDotEnv() throws IOException {
        var env = new Properties();
        try (var reader = Files.newBufferedReader(Path.of(".env"))) {
            env.load(reader);
        }
        return env.getProperty("ORS_API_KEY");
    }
}
