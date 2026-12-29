package com.fifteenminutecity.adapter.out.places.overpass;

import static org.assertj.core.api.Assertions.assertThat;

import com.fifteenminutecity.config.OverpassProperties;
import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.Place;
import java.time.Duration;
import java.util.EnumSet;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.web.client.RestClient;

/** Calls the REAL Overpass once. Run by hand only, like NominatimManualCheck. */
@EnabledIfSystemProperty(named = "real.api", matches = "true")
class OverpassManualCheck {

    @Test
    void findsRealPlacesInLublin() {
        var adapter = new OverpassPlacesAdapter(
                RestClient.builder(),
                HttpClientSettings.defaults(),
                new OverpassProperties("https://overpass.private.coffee", Duration.ofSeconds(30)));

        var places = adapter.findNearby(new Coordinates(51.2465, 22.5603), 1200, EnumSet.allOf(Category.class));

        System.out.println("Overpass found " + places.size() + " places");
        places.stream()
                .collect(Collectors.groupingBy(Place::type, TreeMap::new, Collectors.toList()))
                .forEach((type, found) -> System.out.println(
                        type + ": " + found.size() + ", for example " + found.getFirst().name().orElse("(no name)")));
        assertThat(places)
                .extracting(Place::category)
                .contains(Category.GROCERIES, Category.PUBLIC_TRANSPORT, Category.GREEN_SPACE);
    }
}
