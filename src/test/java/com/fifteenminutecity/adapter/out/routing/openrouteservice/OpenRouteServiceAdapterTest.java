package com.fifteenminutecity.adapter.out.routing.openrouteservice;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.okForContentType;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.fifteenminutecity.config.OpenRouteServiceProperties;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.PlaceType;
import com.fifteenminutecity.domain.model.TravelMode;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** WireMock plays openrouteservice. */
class OpenRouteServiceAdapterTest {

    private static final Coordinates NARUTOWICZA_10 = new Coordinates(51.2465, 22.5603);
    private static final Duration QUARTER = Duration.ofMinutes(15);
    private static final Place PARK =
            new Place(Optional.of("Ogród Saski"), PlaceType.PARK, new Coordinates(51.2486, 22.5479));
    private static final Place BAKERY =
            new Place(Optional.empty(), PlaceType.BAKERY, new Coordinates(51.2471, 22.5589));

    // Without http2PlainDisabled, WireMock loses the JSON body when Java's client offers HTTP/2
    @RegisterExtension
    static final WireMockExtension ORS = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort().http2PlainDisabled(true))
            .build();

    private final OpenRouteServiceAdapter adapter = adapterWithTimeout(Duration.ofSeconds(10));

    private static OpenRouteServiceAdapter adapterWithTimeout(Duration timeout) {
        var requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(timeout);
        return new OpenRouteServiceAdapter(
                RestClient.builder().requestFactory(requestFactory),
                new OpenRouteServiceProperties(ORS.baseUrl(), "test-key"));
    }

    private static void orsAnswers(ResponseDefinitionBuilder answer) {
        ORS.stubFor(post(anyUrl()).willReturn(answer));
    }

    /** One square with a hole in it. */
    private static ResponseDefinitionBuilder squareZone() {
        return okForContentType("application/geo+json;charset=UTF-8", """
                {"type": "FeatureCollection", "features": [{"type": "Feature",
                  "properties": {"value": 900.0},
                  "geometry": {"type": "Polygon", "coordinates": [
                    [[22.55, 51.24], [22.57, 51.24], [22.57, 51.25], [22.55, 51.25], [22.55, 51.24]],
                    [[22.560, 51.244], [22.561, 51.244], [22.561, 51.245], [22.560, 51.244]]]}}]}
                """);
    }

    private static ResponseDefinitionBuilder twoTimes() {
        return okJson("""
                {"durations": [[843.4, 95.6]], "distances": [[1171.5, 132.79]]}
                """);
    }

    @Test
    void turnsTheIsochroneIntoOurZone() {
        orsAnswers(squareZone());

        var zone = adapter.findReachableZone(NARUTOWICZA_10, TravelMode.WALK, QUARTER);

        // Latitude first now, and without the hole
        assertThat(zone.outline())
                .containsExactly(
                        new Coordinates(51.24, 22.55),
                        new Coordinates(51.24, 22.57),
                        new Coordinates(51.25, 22.57),
                        new Coordinates(51.25, 22.55),
                        new Coordinates(51.24, 22.55));
    }

    @Test
    void asksForTheZoneInSecondsWithLongitudeFirst() {
        orsAnswers(squareZone());

        adapter.findReachableZone(NARUTOWICZA_10, TravelMode.WALK, QUARTER);

        ORS.verify(1, postRequestedFor(urlEqualTo("/v2/isochrones/foot-walking"))
                .withHeader("Authorization", equalTo("test-key"))
                .withRequestBody(equalToJson("""
                        {"locations": [[22.5603, 51.2465]], "range": [900], "range_type": "time"}
                        """)));
    }

    @Test
    void turnsTheMatrixIntoTimesAndDistances() {
        orsAnswers(twoTimes());

        assertThat(adapter.measure(NARUTOWICZA_10, TravelMode.WALK, List.of(PARK, BAKERY)))
                .containsExactly(
                        new NearestPlace(PARK, Duration.ofSeconds(843), 1172),
                        new NearestPlace(BAKERY, Duration.ofSeconds(96), 133));
    }

    @Test
    void asksForTheWayFromTheStartToEachPlace() {
        orsAnswers(twoTimes());

        adapter.measure(NARUTOWICZA_10, TravelMode.WALK, List.of(PARK, BAKERY));

        ORS.verify(1, postRequestedFor(urlEqualTo("/v2/matrix/foot-walking"))
                .withHeader("Authorization", equalTo("test-key"))
                .withRequestBody(equalToJson("""
                        {"locations": [[22.5603, 51.2465], [22.5479, 51.2486], [22.5589, 51.2471]],
                         "sources": ["0"], "destinations": ["1", "2"], "metrics": ["duration", "distance"]}
                        """)));
    }

    @Test
    void bikeUsesTheCyclingProfile() {
        orsAnswers(squareZone());
        adapter.findReachableZone(NARUTOWICZA_10, TravelMode.BIKE, QUARTER);
        orsAnswers(twoTimes());
        adapter.measure(NARUTOWICZA_10, TravelMode.BIKE, List.of(PARK, BAKERY));

        ORS.verify(1, postRequestedFor(urlEqualTo("/v2/isochrones/cycling-regular")));
        ORS.verify(1, postRequestedFor(urlEqualTo("/v2/matrix/cycling-regular")));
    }

    @Test
    void placeWithNoWayToItIsLeftOut() {
        orsAnswers(okJson("""
                {"durations": [[null, 95.6]], "distances": [[null, 132.79]]}
                """));

        // The bakery keeps its own time, it doesn't move to the park's position
        assertThat(adapter.measure(NARUTOWICZA_10, TravelMode.WALK, List.of(PARK, BAKERY)))
                .containsExactly(new NearestPlace(BAKERY, Duration.ofSeconds(96), 133));
    }

    @Test
    void noPlacesMeansNoRequest() {
        assertThat(adapter.measure(NARUTOWICZA_10, TravelMode.WALK, List.of())).isEmpty();

        ORS.verify(0, postRequestedFor(anyUrl()));
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 404, 429, 503})
    void errorStatusIsAnError(int status) {
        orsAnswers(aResponse().withStatus(status));

        assertRoutingFails(() -> adapter.findReachableZone(NARUTOWICZA_10, TravelMode.WALK, QUARTER));
        assertRoutingFails(() -> adapter.measure(NARUTOWICZA_10, TravelMode.WALK, List.of(PARK)));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "{ broken",
                "{}",
                "{\"features\": []}",
                "{\"features\": [{\"geometry\": {\"coordinates\": []}}]}",
                // Not closed: the last point is not the first one
                "{\"features\": [{\"geometry\": {\"coordinates\": [[[22.1, 51.1], [22.2, 51.1], [22.2, 51.2], [22.1, 51.2]]]}}]}"
            })
    void unusableZoneIsAnError(String body) {
        orsAnswers(okJson(body));

        assertRoutingFails(() -> adapter.findReachableZone(NARUTOWICZA_10, TravelMode.WALK, QUARTER));
    }

    /** We ask about two places, so one number is not enough: we can't know whose it is. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"durations\": [[95.6, 843.4]]}",
                "{\"durations\": [[95.6]], \"distances\": [[132.7]]}",
                "{\"durations\": [], \"distances\": []}"
            })
    void unusableMatrixIsAnError(String body) {
        orsAnswers(okJson(body));

        assertRoutingFails(() -> adapter.measure(NARUTOWICZA_10, TravelMode.WALK, List.of(PARK, BAKERY)));
    }

    @Test
    void doesNotWaitForeverForASlowAnswer() {
        orsAnswers(twoTimes().withFixedDelay(2_000));

        assertRoutingFails(() -> adapterWithTimeout(Duration.ofMillis(300))
                .measure(NARUTOWICZA_10, TravelMode.WALK, List.of(PARK, BAKERY)));
    }

    // Real answers, saved by OpenRouteServiceManualCheck

    @ParameterizedTest
    @CsvSource({"zone-walk, WALK", "zone-bike, BIKE"})
    void understandsARealZone(String recording, TravelMode mode) throws IOException {
        orsAnswers(recorded(recording));

        // All of Lublin fits in this box. Swapped coordinates would not
        assertThat(adapter.findReachableZone(NARUTOWICZA_10, mode, QUARTER).outline())
                .allMatch(point -> point.latitude() > 51.1 && point.latitude() < 51.4)
                .allMatch(point -> point.longitude() > 22.3 && point.longitude() < 22.8);
    }

    @ParameterizedTest
    @CsvSource({"times-walk, WALK", "times-bike, BIKE"})
    void understandsRealTimes(String recording, TravelMode mode) throws IOException {
        orsAnswers(recorded(recording));
        // The same two places as in the recording
        var castle = new Place(Optional.of("Lublin Castle"), PlaceType.PARK, new Coordinates(51.2505, 22.5722));

        assertThat(adapter.measure(NARUTOWICZA_10, mode, List.of(PARK, castle)))
                .hasSize(2)
                .allMatch(place -> place.travelTime().compareTo(Duration.ofMinutes(45)) < 0)
                .allMatch(place -> place.distanceMeters() > 50 && place.distanceMeters() < 4_000);
    }

    /** The second place was in the middle of a lake. */
    @Test
    void understandsARealPlaceThatNobodyCanReach() throws IOException {
        orsAnswers(recorded("times-unreachable"));
        var lake = new Place(Optional.empty(), PlaceType.PARK, new Coordinates(54.712, 17.385));

        assertThat(adapter.measure(NARUTOWICZA_10, TravelMode.WALK, List.of(PARK, lake)))
                .extracting(NearestPlace::place)
                .containsExactly(PARK);
    }

    private static ResponseDefinitionBuilder recorded(String name) throws IOException {
        var file = new ClassPathResource("wiremock/openrouteservice/" + name + ".json");
        return okJson(file.getContentAsString(StandardCharsets.UTF_8));
    }

    private static void assertRoutingFails(ThrowingCallable call) {
        assertThatExceptionOfType(ExternalServiceException.class)
                .isThrownBy(call)
                .withMessage("openrouteservice did not give a usable answer");
    }
}
