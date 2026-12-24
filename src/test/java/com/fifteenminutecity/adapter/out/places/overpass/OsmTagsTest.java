package com.fifteenminutecity.adapter.out.places.overpass;

import static org.assertj.core.api.Assertions.assertThat;

import com.fifteenminutecity.domain.model.PlaceType;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.FieldSource;

class OsmTagsTest {

    @ParameterizedTest
    @EnumSource
    void everyPlaceTypeHasATag(PlaceType type) {
        assertThat(OsmTags.ALL).extracting(OsmTags.Tag::type).contains(type);
    }

    /** A tag missing from the query would give no error, just "no theatres nearby" everywhere. */
    @ParameterizedTest
    @FieldSource("com.fifteenminutecity.adapter.out.places.overpass.OsmTags#ALL")
    void theQueryAsksForEveryTag(OsmTags.Tag tag) {
        assertThat(OverpassPlacesAdapter.QUERY.lines())
                .anyMatch(line -> line.contains("[\"" + tag.key() + "\"")
                        && line.matches(".*\\b" + tag.value() + "\\b.*"));
    }

    @Test
    void busStopThatIsAlsoAPlatformIsABusStop() {
        assertThat(OsmTags.toPlaceType(Map.of("public_transport", "platform", "highway", "bus_stop")))
                .contains(PlaceType.BUS_STOP);
    }

    @Test
    void unknownTagsHaveNoPlaceType() {
        assertThat(OsmTags.toPlaceType(Map.of("shop", "florist"))).isEmpty();
        assertThat(OsmTags.toPlaceType(Map.of())).isEmpty();
    }
}
