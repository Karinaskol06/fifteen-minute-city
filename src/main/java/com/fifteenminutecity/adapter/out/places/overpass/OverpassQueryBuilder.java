package com.fifteenminutecity.adapter.out.places.overpass;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.Coordinates;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Builder: writes the text of an Overpass query piece by piece. The tags come from {@link OsmTags}. */
final class OverpassQueryBuilder {

    // 128 MiB. Without it Overpass reserves 512, and a busy server refuses more often
    private static final int MAX_SIZE_BYTES = 128 * 1024 * 1024;

    // Builder's memory (aren't final because filled in later)
    private Coordinates center;
    private int radiusMeters;
    private Set<Category> categories = Set.of();
    private int timeoutSeconds;

    /** Optional values have their own methods, that can change the defaults */
    // The point and the radius belong together (radius around the point)
    OverpassQueryBuilder around(Coordinates center, int radiusMeters) {
        this.center = center;
        this.radiusMeters = radiusMeters;
        return this;
    }

    OverpassQueryBuilder categories(Set<Category> categories) {
        this.categories = categories;
        return this;
    }

    OverpassQueryBuilder timeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
        return this;
    }

    /** The finished text: answer in JSON, everything around the point that has one of our tags. */
    String build() {
        checkNothingIsMissing();
        var query = new StringBuilder()
                .append("[out:json][timeout:" + timeoutSeconds + "][maxsize:" + MAX_SIZE_BYTES + "];\n")
                .append("(\n");
        valuesByKey().forEach((key, values) ->
                query.append("  " + line(key, values) + "\n"));

        return query.append(");\n").append("out center;\n").toString();
    }

    // Overpass would accept a query without these, and answer "nothing found"
    private void checkNothingIsMissing() {
        if (center == null || radiusMeters <= 0) {
            throw new IllegalStateException("The query needs a point and a radius above 0");
        }
        if (categories.isEmpty()) {
            throw new IllegalStateException("The query needs at least one category");
        }
        if (timeoutSeconds <= 0) {
            throw new IllegalStateException("The query needs a timeout above 0");
        }
    }

    /** For groceries: shop = [supermarket, convenience, bakery], amenity = [marketplace]. */
    // For each big category collect small related ones
    private Map<String, List<String>> valuesByKey() {
        // LinkedHashMap keeps the order, so the same request always gives the same text
        Map<String, List<String>> values = new LinkedHashMap<>();
        for (OsmTags.Tag tag : OsmTags.ALL) {
            // The row -> its type -> its category
            if (categories.contains(tag.type().category())) {
                values.computeIfAbsent(tag.key(), key -> new ArrayList<>()).add(tag.value());
            }
        }
        return values;
    }

    /** nwr: nodes, ways and relations, so points and areas. */
    private String line(String key, List<String> values) {
        String around = "nwr(around:" + radiusMeters + "," + center.latitude() + "," + center.longitude() + ")";
        String tag = values.size() == 1
                ? "[\"" + key + "\"=\"" + values.getFirst() + "\"]"
                // ^ and $: the whole value must match, not only a part of it
                : "[\"" + key + "\"~\"^(" + String.join("|", values) + ")$\"]";
        // No private spots
        String notPrivate = key.equals("leisure") ? "[\"access\"!~\"^(private|no)$\"]" : "";
        return around + tag + notPrivate + ";";
    }
}
