package com.fifteenminutecity.domain.model;

/** A point on Earth in degrees, latitude first */
public record Coordinates(double latitude, double longitude) {

    public Coordinates {
        // latitude < -90 || latitude > 90 would let NaN through
        if (!(latitude >= -90 && latitude <= 90)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90, got " + latitude);
        }
        if (!(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180, got " + longitude);
        }
    }
}
