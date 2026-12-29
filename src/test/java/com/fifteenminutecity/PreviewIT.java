package com.fifteenminutecity;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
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
        // In the order of overpass/lublin.json: shop, park, bus stop, school, playground
        APIS.stubFor(post("/v2/matrix/foot-walking").willReturn(okJson("""
                {"durations": [[95.6, 750.7, 88.0, null, 901.0]], "distances": [[132.8, 1042.7, 122.0, null, 1251.0]]}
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

    private static String recorded(String api) throws IOException {
        return new ClassPathResource("wiremock/" + api + "/lublin.json").getContentAsString(StandardCharsets.UTF_8);
    }
}
