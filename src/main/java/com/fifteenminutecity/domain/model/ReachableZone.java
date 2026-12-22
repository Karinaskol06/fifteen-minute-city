package com.fifteenminutecity.domain.model;

import java.util.List;

/** The area reachable within the time limit */
public record ReachableZone(List<Coordinates> outline) {

    /** A triangle, the smallest area: 3 corners + the first one */
    // Usually will be more like an uneven oval
    private static final int MIN_POINTS = 4;

    public ReachableZone {
        // Own unchangeable copy, not just a reference to a changeable list
        // Caller can't change the data later
        outline = List.copyOf(outline);
        if (outline.size() < MIN_POINTS) {
            throw new IllegalArgumentException(
                    "Outline needs at least " + MIN_POINTS + " points, got " + outline.size());
        }
        // Border isn't closed
        if (!outline.getFirst().equals(outline.getLast())) {
            throw new IllegalArgumentException("Outline must end at the point where it starts");
        }
    }
}
