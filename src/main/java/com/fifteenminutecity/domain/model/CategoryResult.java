package com.fifteenminutecity.domain.model;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** The closest places of one category, closest first. Empty when nothing is within the time limit. */
public record CategoryResult(Category category, List<NearestPlace> nearest) {

    public static final int MAX_PLACES = 5;

    // Same time: the shorter way wins
    private static final Comparator<NearestPlace> CLOSEST_FIRST =
            Comparator.comparing(NearestPlace::travelTime).thenComparingInt(NearestPlace::distanceMeters);

    public CategoryResult {
        Objects.requireNonNull(category, "category");
        nearest = List.copyOf(nearest);
        if (nearest.size() > MAX_PLACES) {
            throw new IllegalArgumentException("At most " + MAX_PLACES + " places, got " + nearest.size());
        }
        for (NearestPlace found : nearest) {
            if (found.place().category() != category) {
                throw new IllegalArgumentException(
                        "Result for " + category + " got a place from " + found.place().category());
            }
        }
        if (!nearest.equals(sorted(nearest))) {
            throw new IllegalArgumentException("Places must be sorted, closest first");
        }
    }

    /** Picks closest places per category from everything that was measured. */
    // Static because there is nothing to call it on yet
    public static CategoryResult closestOf(Category category, List<NearestPlace> measured, Duration timeLimit) {
        List<NearestPlace> withinLimit = measured.stream()
                .filter(found -> found.place().category() == category)
                .filter(found -> found.travelTime().compareTo(timeLimit) <= 0)
                .toList();
        return new CategoryResult(category, sorted(withinLimit).stream().limit(MAX_PLACES).toList());
    }

    public boolean isReached() {
        return !nearest.isEmpty();
    }

    private static List<NearestPlace> sorted(List<NearestPlace> places) {
        return places.stream().sorted(CLOSEST_FIRST).toList();
    }
}
