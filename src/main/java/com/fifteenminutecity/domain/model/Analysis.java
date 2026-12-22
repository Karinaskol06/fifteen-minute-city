package com.fifteenminutecity.domain.model;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Everything found for one address. The id is part of the shareable link.
 * A category missing from the results was not asked for; nothing nearby is an empty result.
 */
public record Analysis(
        UUID id,
        GeocodedLocation location,
        TravelMode mode,
        Duration timeLimit,
        Score score,
        ReachableZone zone,
        Map<Category, CategoryResult> results) {

    public Analysis {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(timeLimit, "timeLimit");
        Objects.requireNonNull(score, "score");
        Objects.requireNonNull(zone, "zone");
        if (!timeLimit.isPositive()) {
            throw new IllegalArgumentException("Time limit must be positive, got " + timeLimit);
        }
        if (results.isEmpty()) {
            throw new IllegalArgumentException("Analysis needs at least one category");
        }
        // Go through the map, entry is a pair
        for (Map.Entry<Category, CategoryResult> entry : results.entrySet()) {
            checkResult(entry.getKey(), entry.getValue(), timeLimit);
        }
        // Forbid changes, EnumMap keeps the order of the enum
        results = Collections.unmodifiableMap(new EnumMap<>(results));
    }

    private static void checkResult(Category category, CategoryResult result, Duration timeLimit) {
        if (result.category() != category) {
            throw new IllegalArgumentException("Key " + category + " has a result for " + result.category());
        }
        for (NearestPlace found : result.nearest()) {
            if (found.travelTime().compareTo(timeLimit) > 0) {
                throw new IllegalArgumentException(
                        "Place is " + found.travelTime() + " away, over the limit of " + timeLimit);
            }
        }
    }
}
