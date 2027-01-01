package com.fifteenminutecity.adapter.out.places.overpass;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.notContaining;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.fifteenminutecity.config.OverpassProperties;
import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.PlaceType;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.client.RestClient;

/** WireMock plays Overpass, as it played Nominatim in the first adapter. */
class OverpassPlacesAdapterTest {

    private static final Coordinates NARUTOWICZA_10 = new Coordinates(51.2465, 22.5603);
    private static final Set<Category> ALL_CATEGORIES = EnumSet.allOf(Category.class);

    @RegisterExtension
    static final WireMockExtension OVERPASS =
            WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    private final OverpassPlacesAdapter adapter = adapterWithTimeout(Duration.ofSeconds(10));

    private static OverpassPlacesAdapter adapterWithTimeout(Duration timeout) {
        return new OverpassPlacesAdapter(
                RestClient.builder(),
                HttpClientSettings.defaults(),
                new OverpassProperties(OVERPASS.baseUrl(), timeout));
    }

    private static void overpassAnswers(ResponseDefinitionBuilder answer) {
        OVERPASS.stubFor(post(urlEqualTo("/api/interpreter")).willReturn(answer));
    }

    private static ResponseDefinitionBuilder fivePlacesInLublin() throws IOException {
        return okJson(new ClassPathResource("wiremock/overpass/lublin.json")
                .getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    void turnsOverpassJsonIntoOurPlaces() throws IOException {
        overpassAnswers(fivePlacesInLublin());

        List<Place> places = adapter.findNearby(NARUTOWICZA_10, 1200, ALL_CATEGORIES);

        assertThat(places)
                .containsExactly(
                        // A point: lat and lon
                        new Place(
                                Optional.of("Żabka"),
                                PlaceType.CONVENIENCE_STORE,
                                new Coordinates(51.2471, 22.5589)),
                        // An area: center
                        new Place(Optional.of("Ogród Saski"), PlaceType.PARK, new Coordinates(51.2486, 22.5479)),
                        new Place(
                                Optional.of("Narutowicza 01"),
                                PlaceType.BUS_STOP,
                                new Coordinates(51.2459, 22.5611)),
                        new Place(
                                Optional.of("Szkoła Podstawowa"),
                                PlaceType.SCHOOL,
                                new Coordinates(51.2442, 22.5571)),
                        new Place(Optional.empty(), PlaceType.PLAYGROUND, new Coordinates(51.2478, 22.5622)));
    }

    @Test
    void sendsOneQueryAroundThePoint() {
        overpassAnswers(okJson("{\"elements\": []}"));

        adapter.findNearby(NARUTOWICZA_10, 1200, ALL_CATEGORIES);

        // Radius, then latitude, then longitude.
        // One withFormParam with and(): a second one for "data" would replace the first
        OVERPASS.verify(1, postRequestedFor(urlEqualTo("/api/interpreter"))
                .withFormParam("data", containing("nwr(around:1200,51.2465,22.5603)[\"shop\"~")
                        .and(containing("[timeout:25][maxsize:134217728];"))
                        .and(containing("out center;")))
                .withHeader("User-Agent", equalTo("fifteen-minute-city")));
    }

    @Test
    void returnsOnlyTheCategoriesWeAskedFor() throws IOException {
        overpassAnswers(fivePlacesInLublin());

        List<Place> places =
                adapter.findNearby(NARUTOWICZA_10, 1200, Set.of(Category.GROCERIES, Category.EDUCATION));

        assertThat(places)
                .extracting(Place::type)
                .containsExactly(PlaceType.CONVENIENCE_STORE, PlaceType.SCHOOL);
        // Overpass is not even asked for parks, so it has less work
        OVERPASS.verify(1, postRequestedFor(urlEqualTo("/api/interpreter"))
                .withFormParam("data", containing("supermarket").and(notContaining("leisure"))));
    }

    @Test
    void nothingNearbyIsAnEmptyList() {
        overpassAnswers(okJson("{\"elements\": []}"));

        assertThat(adapter.findNearby(NARUTOWICZA_10, 1200, ALL_CATEGORIES)).isEmpty();
    }

    @Test
    void skipsOnlyTheElementsItCannotUse() {
        overpassAnswers(okJson("""
                {"elements": [
                  {"type": "node", "id": 1, "lat": 51.24, "lon": 22.56},
                  {"type": "node", "id": 2, "lat": 51.24, "lon": 22.56, "tags": {"shop": "florist"}},
                  {"type": "relation", "id": 3, "tags": {"leisure": "park"}},
                  {"type": "node", "id": 4, "lat": 51.24, "lon": 22.56, "tags": {"amenity": "pharmacy"}}
                ]}
                """));

        assertThat(adapter.findNearby(NARUTOWICZA_10, 1200, ALL_CATEGORIES))
                .extracting(Place::type)
                .containsExactly(PlaceType.PHARMACY);
    }

    /** Status 200 and a valid list, but the search was cut off in the middle. */
    @ParameterizedTest
    @ValueSource(strings = {"Query timed out", "Query run out of memory"})
    void queryThatWasCutOffIsAnError(String reason) {
        overpassAnswers(okJson("""
                {"elements": [{"type": "node", "id": 1, "lat": 51.24, "lon": 22.56, "tags": {"shop": "bakery"}}],
                 "remark": "runtime error: %s in \\"query\\" at line 4."}
                """.formatted(reason)));

        assertSearchFails(adapter);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 429, 504})
    void errorIsNotTheSameAsNothingNearby(int status) {
        overpassAnswers(aResponse().withStatus(status));

        assertSearchFails(adapter);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{ broken"})
    void unusableAnswerIsAnError(String body) {
        overpassAnswers(okJson(body));

        assertSearchFails(adapter);
    }

    @Test
    void doesNotWaitForeverForASlowAnswer() {
        overpassAnswers(okJson("{\"elements\": []}").withFixedDelay(2_000));

        assertSearchFails(adapterWithTimeout(Duration.ofMillis(300)));
    }

    private static void assertSearchFails(OverpassPlacesAdapter adapter) {
        assertThatExceptionOfType(ExternalServiceException.class)
                .isThrownBy(() -> adapter.findNearby(NARUTOWICZA_10, 1200, ALL_CATEGORIES))
                .withMessage("Overpass did not give a usable answer");
    }
}
