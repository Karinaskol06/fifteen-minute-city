package com.fifteenminutecity.application;

import static com.fifteenminutecity.domain.model.Category.CULTURE;
import static com.fifteenminutecity.domain.model.Category.GROCERIES;
import static com.fifteenminutecity.domain.model.Category.SPORT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.InstanceOfAssertFactories.list;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.TravelMode;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Pattern proof for Builder: defaults, readable calls, one place with checks, a result that can't change. */
class AnalysisRequestTest {

    private static final String ADDRESS = "ul. Narutowicza 10, Lublin";

    @Test
    void onlyTheAddressIsNeeded() {
        AnalysisRequest request = AnalysisRequest.builder(ADDRESS).build();

        assertThat(request.address()).isEqualTo(ADDRESS);
        assertThat(request.mode()).isEqualTo(TravelMode.WALK);
        assertThat(request.timeLimit()).isEqualTo(Duration.ofMinutes(15));
        assertThat(request.profile()).isEqualTo("standard");
        assertThat(request.categories()).containsExactly(Category.values());
    }

    @Test
    void everythingElseCanBeChosen() {
        AnalysisRequest request = AnalysisRequest.builder(ADDRESS)
                .mode(TravelMode.BIKE)
                .minutes(20)
                .profile("student")
                .categories(Set.of(SPORT, GROCERIES))
                .build();

        assertThat(request.mode()).isEqualTo(TravelMode.BIKE);
        assertThat(request.timeLimit()).isEqualTo(Duration.ofMinutes(20));
        assertThat(request.profile()).isEqualTo("student");
        // In the order of the enum, not in the order we wrote them
        assertThat(request.categories()).containsExactly(GROCERIES, SPORT);
    }

    @Test
    void allProblemsAreReportedAtOnce() {
        var wrong = AnalysisRequest.builder(" ").mode(null).minutes(45).profile("").categories(Set.of());

        assertThatExceptionOfType(InvalidRequestException.class)
                .isThrownBy(wrong::build)
                .extracting(InvalidRequestException::problems, list(String.class))
                .containsExactly(
                        "Address must not be empty",
                        "Travel mode must not be empty",
                        "Minutes must be between 5 and 30, got 45",
                        "Profile must not be empty",
                        "At least one category is needed");
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 30})
    void fiveAndThirtyMinutesAreAllowed(int minutes) {
        assertThat(AnalysisRequest.builder(ADDRESS).minutes(minutes).build().timeLimit())
                .isEqualTo(Duration.ofMinutes(minutes));
    }

    @ParameterizedTest
    @ValueSource(ints = {-15, 0, 4, 31})
    void otherTimesAreRefused(int minutes) {
        assertProblem(
                AnalysisRequest.builder(ADDRESS).minutes(minutes),
                "Minutes must be between 5 and 30, got " + minutes);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void emptyAddressIsRefused(String address) {
        assertProblem(AnalysisRequest.builder(address), "Address must not be empty");
    }

    @Test
    void addressHasAMaximumLength() {
        assertThat(AnalysisRequest.builder("a".repeat(200)).build().address()).hasSize(200);
        assertProblem(
                AnalysisRequest.builder("a".repeat(201)), "Address must have at most 200 characters, got 201");
    }

    @Test
    void missingProfileAndCategoriesAreRefused() {
        assertProblem(AnalysisRequest.builder(ADDRESS).profile(null), "Profile must not be empty");
        assertProblem(AnalysisRequest.builder(ADDRESS).categories(null), "At least one category is needed");
    }

    @Test
    void spacesAroundTheAddressAreRemoved() {
        assertThat(AnalysisRequest.builder("  Rynek 1 ").build().address()).isEqualTo("Rynek 1");
    }

    @Test
    void finishedRequestCannotChange() {
        Set<Category> mine = EnumSet.of(CULTURE);
        var builder = AnalysisRequest.builder(ADDRESS).categories(mine);
        AnalysisRequest request = builder.build();

        // Neither through my own set, nor through the builder, nor through the request
        mine.add(SPORT);
        builder.minutes(30);

        assertThat(request.categories()).containsExactly(CULTURE);
        assertThat(request.timeLimit()).isEqualTo(Duration.ofMinutes(15));
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> request.categories().add(SPORT));
    }

    @Test
    void thereIsNoWayAroundTheBuilder() {
        assertThat(AnalysisRequest.class.getConstructors()).isEmpty();
    }

    private static void assertProblem(AnalysisRequest.Builder builder, String problem) {
        assertThatExceptionOfType(InvalidRequestException.class)
                .isThrownBy(builder::build)
                .withMessage(problem);
    }
}
