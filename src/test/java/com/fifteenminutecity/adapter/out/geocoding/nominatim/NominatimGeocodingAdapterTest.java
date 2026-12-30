package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.fifteenminutecity.config.NominatimProperties;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** WireMock plays Nominatim: a real HTTP server on this machine that sends prepared answers. */
class NominatimGeocodingAdapterTest {

    @RegisterExtension
    static final WireMockExtension NOMINATIM =
            WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    private final FakeAppTime time = new FakeAppTime();
    private final NominatimGeocodingAdapter adapter = adapterWithTimeout(Duration.ofSeconds(10));

    private NominatimGeocodingAdapter adapterWithTimeout(Duration timeout) {
        var requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(timeout);
        var properties = new NominatimProperties(NOMINATIM.baseUrl(), "test@example.com", Duration.ofSeconds(1));
        return new NominatimGeocodingAdapter(
                RestClient.builder().requestFactory(requestFactory),
                properties,
                new RequestThrottle(properties, time));
    }

    private static void nominatimAnswers(ResponseDefinitionBuilder answer) {
        NOMINATIM.stubFor(get(urlPathEqualTo("/search")).willReturn(answer));
    }

    @Test
    void turnsNominatimJsonIntoOurLocation() throws IOException {
        nominatimAnswers(okJson(new ClassPathResource("wiremock/nominatim/lublin.json")
                .getContentAsString(StandardCharsets.UTF_8)));

        GeocodedLocation location = adapter.findByAddress("ul. Narutowicza 10, Lublin").orElseThrow();

        // Text "51.2465" in the JSON, a number here
        assertThat(location.coordinates()).isEqualTo(new Coordinates(51.2465, 22.5603));
        assertThat(location.displayName()).startsWith("10, Narutowicza");
        assertThat(location.district()).contains("Śródmieście");
        assertThat(location.city()).contains("Lublin");
    }

    @Test
    void followsNominatimRules() {
        nominatimAnswers(okJson("[]"));

        adapter.findByAddress("ul. Narutowicza 10, Lublin");

        NOMINATIM.verify(1, getRequestedFor(urlPathEqualTo("/search"))
                .withQueryParam("q", equalTo("ul. Narutowicza 10, Lublin"))
                .withQueryParam("format", equalTo("jsonv2"))
                .withQueryParam("countrycodes", equalTo("pl"))
                .withQueryParam("addressdetails", equalTo("1"))
                .withQueryParam("limit", equalTo("1"))
                .withHeader("User-Agent", equalTo("fifteen-minute-city (contact: test@example.com)")));
    }

    /** Also after an error: Nominatim counts that request too. */
    @Test
    void everySearchWaitsForItsTurn() {
        nominatimAnswers(okJson("[]"));
        adapter.findByAddress("Rynek 1");
        nominatimAnswers(aResponse().withStatus(500));
        assertSearchFails(adapter);
        nominatimAnswers(okJson("[]"));
        adapter.findByAddress("Rynek 2");

        assertThat(time.sleeps()).containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(1));
    }

    @Test
    void villageHasNoDistrict() {
        nominatimAnswers(okJson("""
                [{"lat": "51.31", "lon": "22.65", "display_name": "7, Wólka",
                  "address": {"house_number": "7", "village": "Wólka"}}]
                """));

        GeocodedLocation location = adapter.findByAddress("Wólka 7").orElseThrow();

        assertThat(location.district()).isEmpty();
        assertThat(location.city()).contains("Wólka");
    }

    @Test
    void unknownAddressIsEmpty() {
        nominatimAnswers(okJson("[]"));

        assertThat(adapter.findByAddress("no such street 999")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Łąkowa 5&countrycodes=de", "Długa 1 #3", "Rynek 5+7", "Rynek {5} 100%"})
    void specialCharactersStayPartOfTheAddress(String address) {
        nominatimAnswers(okJson("[]"));

        adapter.findByAddress(address);

        NOMINATIM.verify(getRequestedFor(urlPathEqualTo("/search"))
                .withQueryParam("q", equalTo(address))
                .withQueryParam("countrycodes", equalTo("pl")));
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 429, 500, 503})
    void errorIsNotTheSameAsNotFound(int status) {
        nominatimAnswers(aResponse().withStatus(status));

        assertSearchFails(adapter);
    }

    @Test
    void brokenOrEmptyAnswerIsAnError() {
        nominatimAnswers(okJson("[{ broken"));
        assertSearchFails(adapter);

        nominatimAnswers(okJson(""));
        assertSearchFails(adapter);
    }

    @Test
    void doesNotWaitForeverForASlowAnswer() {
        nominatimAnswers(okJson("[]").withFixedDelay(2_000));

        assertSearchFails(adapterWithTimeout(Duration.ofMillis(300)));
    }

    private static void assertSearchFails(NominatimGeocodingAdapter adapter) {
        assertThatExceptionOfType(ExternalServiceException.class)
                .isThrownBy(() -> adapter.findByAddress("ul. Narutowicza 10, Lublin"))
                .withMessage("Nominatim did not give a usable answer");
    }
}
