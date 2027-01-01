package com.fifteenminutecity.adapter.out.places.overpass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.Coordinates;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Pattern proof for Builder: the same steps, different pieces, and we compare the exact text. */
class OverpassQueryBuilderTest {

    private static final Coordinates NARUTOWICZA_10 = new Coordinates(51.2465, 22.5603);

    private static OverpassQueryBuilder queryFor(Set<Category> categories) {
        return new OverpassQueryBuilder()
                .around(NARUTOWICZA_10, 1250)
                .categories(categories)
                .timeoutSeconds(25);
    }

    @Test
    void asksForEveryTagWhenAllCategoriesAreWanted() {
        assertThat(queryFor(EnumSet.allOf(Category.class)).build()).isEqualTo("""
                [out:json][timeout:25][maxsize:134217728];
                (
                  nwr(around:1250,51.2465,22.5603)["shop"~"^(supermarket|convenience|bakery)$"];
                  nwr(around:1250,51.2465,22.5603)["amenity"~"^(marketplace|pharmacy|clinic|doctors|school|kindergarten|cafe|restaurant|library|cinema|theatre)$"];
                  nwr(around:1250,51.2465,22.5603)["leisure"~"^(park|playground|sports_centre|fitness_centre|swimming_pool)$"]["access"!~"^(private|no)$"];
                  nwr(around:1250,51.2465,22.5603)["railway"~"^(station|halt|tram_stop)$"];
                  nwr(around:1250,51.2465,22.5603)["highway"="bus_stop"];
                  nwr(around:1250,51.2465,22.5603)["public_transport"="platform"];
                );
                out center;
                """);
    }

    @Test
    void asksOnlyForTheCategoriesWeWant() {
        assertThat(queryFor(Set.of(Category.GREEN_SPACE, Category.GROCERIES)).build()).isEqualTo("""
                [out:json][timeout:25][maxsize:134217728];
                (
                  nwr(around:1250,51.2465,22.5603)["shop"~"^(supermarket|convenience|bakery)$"];
                  nwr(around:1250,51.2465,22.5603)["amenity"="marketplace"];
                  nwr(around:1250,51.2465,22.5603)["leisure"~"^(park|playground)$"]["access"!~"^(private|no)$"];
                );
                out center;
                """);
    }

    /** In Polish a number is written 51,2465. Inside a query that comma would split it in two. */
    @Test
    void numbersHaveADotInEveryLanguage() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.of("pl", "PL"));

            assertThat(queryFor(Set.of(Category.SPORT)).build()).contains("(around:1250,51.2465,22.5603)");
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void aMissingPieceIsAnError() {
        assertMissing(new OverpassQueryBuilder().categories(Set.of(Category.SPORT)).timeoutSeconds(25), "a point");
        assertMissing(queryFor(Set.of(Category.SPORT)).around(NARUTOWICZA_10, 0), "a radius above 0");
        assertMissing(new OverpassQueryBuilder().around(NARUTOWICZA_10, 1250).timeoutSeconds(25), "one category");
        assertMissing(queryFor(Set.of()), "one category");
        assertMissing(queryFor(Set.of(Category.SPORT)).timeoutSeconds(0), "a timeout above 0");
    }

    private static void assertMissing(OverpassQueryBuilder builder, String what) {
        assertThatIllegalStateException().isThrownBy(builder::build).withMessageContaining(what);
    }
}
