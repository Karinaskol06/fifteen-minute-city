package com.fifteenminutecity;

import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.notContaining;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

/** One address through the whole app: controller, service and the three real adapters. WireMock plays the APIs. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class PreviewIT {

    record Preview(String city, Map<String, List<Found>> categories) {}

    record Found(String name, int travelSeconds) {}

    @RegisterExtension
    static final WireMockExtension APIS = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort().http2PlainDisabled(true))
            .build();

    @DynamicPropertySource
    static void useWireMock(DynamicPropertyRegistry registry) {
        registry.add("nominatim.base-url", APIS::baseUrl);
        registry.add("overpass.base-url", APIS::baseUrl);
        registry.add("openrouteservice.base-url", APIS::baseUrl);
    }

    @LocalServerPort
    int port;

    @Test
    void addressBecomesNearestPlaces() throws IOException {
        APIS.stubFor(get(urlPathEqualTo("/search")).willReturn(okJson(recorded("nominatim"))));
        APIS.stubFor(post("/api/interpreter").willReturn(okJson(recorded("overpass"))));
        // By category, closest first: shop, school, bus stop, playground, park
        APIS.stubFor(post("/v2/matrix/foot-walking").willReturn(okJson("""
                {"durations": [[95.6, null, 88.0, 901.0, 750.7]], "distances": [[132.8, null, 122.0, 1251.0, 1042.7]]}
                """)));

        Preview preview = RestClient.create("http://localhost:" + port)
                .get()
                .uri("/api/v1/preview?address={address}", "ul. Narutowicza 10, Lublin")
                .retrieve()
                .body(Preview.class);

        assertThat(preview.city()).isEqualTo("Lublin");
        assertThat(preview.categories()).hasSize(8);
        assertThat(preview.categories().get("GROCERIES")).containsExactly(new Found("Żabka", 96));
        assertThat(preview.categories().get("PUBLIC_TRANSPORT")).containsExactly(new Found("Narutowicza 01", 88));
        // The playground is 1 second too far, and there is no way to the school
        assertThat(preview.categories().get("GREEN_SPACE")).containsExactly(new Found("Ogród Saski", 751));
        assertThat(preview.categories().get("EDUCATION")).isEmpty();
    }

    @Test
    void userChoosesBikeAndOnlyGreenery() throws IOException {
        APIS.stubFor(get(urlPathEqualTo("/search")).willReturn(okJson(recorded("nominatim"))));
        APIS.stubFor(post("/api/interpreter").willReturn(okJson(recorded("overpass"))));
        // Playground, park
        APIS.stubFor(post("/v2/matrix/cycling-regular").willReturn(okJson("""
                {"durations": [[70.0, 250.0]], "distances": [[350.0, 1250.0]]}
                """)));

        Preview preview = RestClient.create("http://localhost:" + port)
                .post()
                .uri("/api/v1/analyses")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"address": "ul. Narutowicza 10, Lublin", "mode": "BIKE", "minutes": 5,
                         "categories": ["GREEN_SPACE"]}
                        """)
                .retrieve()
                .body(Preview.class);

        assertThat(preview.categories())
                .containsOnly(Map.entry("GREEN_SPACE", List.of(new Found(null, 70), new Found("Ogród Saski", 250))));
        // Both builders worked together: 5 minutes by bike became 1500 m, and only greenery was asked for
        APIS.verify(postRequestedFor(urlPathEqualTo("/api/interpreter"))
                .withFormParam("data", containing("around:1500,").and(containing("park")).and(notContaining("shop"))));
    }

    private static String recorded(String api) throws IOException {
        return new ClassPathResource("wiremock/" + api + "/lublin.json").getContentAsString(StandardCharsets.UTF_8);
    }
}
