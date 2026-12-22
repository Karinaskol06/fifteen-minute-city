package com.fifteenminutecity.domain.model;

/** How much of daily life is reachable: 0 is nothing, 100 is everything. */
public record Score(int value) {

    public Score {
        if (value < 0 || value > 100) {
            throw new IllegalArgumentException("Score must be between 0 and 100, got " + value);
        }
    }
}
