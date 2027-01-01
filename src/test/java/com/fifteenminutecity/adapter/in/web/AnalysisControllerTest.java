package com.fifteenminutecity.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fifteenminutecity.application.AddressPreview;
import com.fifteenminutecity.application.AnalysisRequest;
import com.fifteenminutecity.application.AnalyzeAddressService;
import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.CategoryResult;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.model.TravelMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** From the user's JSON to an AnalysisRequest. The service behind it is a mock. */
@WebMvcTest(AnalysisController.class)
@ActiveProfiles("test")
class AnalysisControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    AnalyzeAddressService service;

    private MvcTestResult send(String json) {
        return mvc.post().uri("/api/v1/analyses").contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    /** What the service got after the JSON went through the builder. */
    private AnalysisRequest requestFrom(String json) {
        when(service.preview(any())).thenReturn(Optional.empty());
        send(json);
        var request = ArgumentCaptor.forClass(AnalysisRequest.class);
        verify(service).preview(request.capture());
        return request.getValue();
    }

    /** Every value is different from its default. One we forget to pass on would be replaced without an error. */
    @Test
    void everyValueReachesTheRequest() {
        AnalysisRequest request = requestFrom("""
                {"address": "Rynek 1", "mode": "BIKE", "minutes": 20, "profile": "student",
                 "categories": ["SPORT", "GROCERIES"]}
                """);

        assertThat(request.address()).isEqualTo("Rynek 1");
        assertThat(request.mode()).isEqualTo(TravelMode.BIKE);
        assertThat(request.timeLimit()).isEqualTo(Duration.ofMinutes(20));
        assertThat(request.profile()).isEqualTo("student");
        assertThat(request.categories()).containsExactly(Category.GROCERIES, Category.SPORT);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        """
        {"address": "Rynek 1"}""",
        """
        {"address": "Rynek 1", "mode": null, "minutes": null, "profile": null, "categories": null}"""
    })
    void missingValuesKeepTheDefaultsOfTheBuilder(String json) {
        assertThat(requestFrom(json))
                .usingRecursiveComparison()
                .isEqualTo(AnalysisRequest.builder("Rynek 1").build());
    }

    @Test
    void answerShowsWhatWasUsed() {
        var lublin = new GeocodedLocation(
                new Coordinates(51.2465, 22.5603), "Narutowicza 10", Optional.empty(), Optional.of("Lublin"));
        when(service.preview(any())).thenReturn(Optional.of(new AddressPreview(
                lublin, TravelMode.BIKE, Duration.ofMinutes(20),
                Map.of(Category.SPORT, new CategoryResult(Category.SPORT, List.of())))));

        assertThat(send("""
                {"address": "Narutowicza 10"}""")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"city": "Lublin", "mode": "BIKE", "minutes": 20, "categories": {"SPORT": []}}
                """);
    }

    @Test
    void allProblemsAreListedAtOnce() {
        assertThat(send("""
                {"address": " ", "minutes": 45, "profile": "", "categories": []}
                """))
                .hasStatus(400)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Bad Request", "status": 400,
                  "detail": "Some values are not correct",
                  "problems": [
                    "Address must not be empty",
                    "Minutes must be between 5 and 30, got 45",
                    "Profile must not be empty",
                    "At least one category is needed"
                  ]
                }
                """);
        verifyNoInteractions(service);
    }

    /** The JSON can't even become a DTO, so the builder is not reached. */
    @ParameterizedTest
    @CsvSource(delimiter = ';', textBlock = """
            {"address": "Rynek 1", "mode": "FLY"};             mode can only be one of [WALK, BIKE]
            {"address": "Rynek 1", "minutes": "many"};         minutes has a value of the wrong type
            {"address": "Rynek 1", "categories": "SPORT"};     categories has a value of the wrong type
            {"minutes": 10};                                   Address must not be empty
            """)
    void unreadableValueIsNamed(String json, String problem) {
        assertThat(send(json)).hasStatus(400).bodyJson().extractingPath("$.problems").asArray()
                .containsExactly(problem);
    }

    @ParameterizedTest
    @ValueSource(strings = {"[\"SPORT\", \"WORK\"]", "[null]"})
    void unknownCategoryShowsTheAllowedOnes(String categories) {
        assertThat(send("{\"address\": \"Rynek 1\", \"categories\": " + categories + "}"))
                .hasStatus(400).bodyJson().extractingPath("$.problems[0]").asString()
                .startsWith("categories can only be one of [GROCERIES, HEALTHCARE,");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{\"address\": ", "[]"})
    void brokenJsonIs400(String json) {
        assertThat(send(json)).hasStatus(400).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void unknownAddressIs404() {
        when(service.preview(any())).thenReturn(Optional.empty());

        assertThat(send("""
                {"address": "Atlantis 1"}"""))
                .hasStatus(404).bodyJson().extractingPath("$.detail")
                .isEqualTo("This address was not found in Poland");
    }
}
