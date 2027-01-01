package com.fifteenminutecity.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fifteenminutecity.application.AddressPreview;
import com.fifteenminutecity.application.AnalyzeAddressService;
import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.CategoryResult;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.PlaceType;
import com.fifteenminutecity.domain.model.TravelMode;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Only the web part of the app. The service behind it is a mock. */
@WebMvcTest(PreviewController.class)
@ActiveProfiles("test")
class PreviewControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    AnalyzeAddressService service;

    private MvcTestResult preview(String address) {
        return mvc.get().uri("/api/v1/preview").param("address", address).exchange();
    }

    @Test
    void showsPlacesByCategory() {
        var playground = new Place(Optional.empty(), PlaceType.PLAYGROUND, new Coordinates(51.2478, 22.5622));
        when(service.preview(argThat(request -> request.address().equals("Narutowicza 10, Lublin"))))
                .thenReturn(Optional.of(new AddressPreview(
                        new GeocodedLocation(
                                new Coordinates(51.2465, 22.5603),
                                "10, Narutowicza, Śródmieście",
                                Optional.of("Śródmieście"),
                                Optional.of("Lublin")),
                        TravelMode.WALK,
                        Duration.ofMinutes(15),
                        Map.of(
                                Category.GREEN_SPACE,
                                new CategoryResult(
                                        Category.GREEN_SPACE,
                                        List.of(new NearestPlace(playground, Duration.ofSeconds(170), 236))),
                                Category.CULTURE,
                                new CategoryResult(Category.CULTURE, List.of())))));

        // Strict: a new field must be added here too, so nothing appears in our API by accident
        assertThat(preview("Narutowicza 10, Lublin")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {
                  "address": "10, Narutowicza, Śródmieście", "district": "Śródmieście", "city": "Lublin",
                  "latitude": 51.2465, "longitude": 22.5603, "mode": "WALK", "minutes": 15,
                  "categories": {
                    "GREEN_SPACE": [{"name": null, "type": "PLAYGROUND", "travelSeconds": 170,
                      "distanceMeters": 236, "latitude": 51.2478, "longitude": 22.5622}],
                    "CULTURE": []
                  },
                  "attribution": "© OpenStreetMap contributors, © openrouteservice.org by HeiGIT"
                }
                """);
    }

    @Test
    void unknownAddressIs404() {
        when(service.preview(any())).thenReturn(Optional.empty());

        assertProblem(preview("Atlantis 1"), 404, "This address was not found in Poland");
    }

    @Test
    void brokenServiceIs502WithoutTheDetails() {
        when(service.preview(any()))
                .thenThrow(new ExternalServiceException("Overpass", new RuntimeException("internal details")));

        var result = preview("Narutowicza 10, Lublin");

        assertProblem(result, 502, "Overpass did not give a usable answer");
        assertThat(result).bodyText().doesNotContain("internal details");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankAddressIs400AndNobodyIsAsked(String address) {
        assertProblem(preview(address), 400, "Some values are not correct");

        verifyNoInteractions(service);
    }

    @Test
    void tooLongAddressIs400() {
        assertThat(preview("a".repeat(201))).hasStatus(400).bodyJson().extractingPath("$.problems").asArray()
                .containsExactly("Address must have at most 200 characters, got 201");
    }

    @Test
    void missingAddressIs400() {
        assertProblem(
                mvc.get().uri("/api/v1/preview").exchange(), 400, "Required parameter 'address' is not present.");
    }

    private static void assertProblem(MvcTestResult result, int status, String detail) {
        assertThat(result).hasStatus(status).hasContentType("application/problem+json");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(detail);
    }
}
