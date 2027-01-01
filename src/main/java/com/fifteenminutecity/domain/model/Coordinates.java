package com.fifteenminutecity.domain.model;

/** A point on Earth in degrees, latitude first */
public record Coordinates(double latitude, double longitude) {

    private static final double EARTH_RADIUS_METERS = 6_371_000;

    public Coordinates {
        // latitude < -90 || latitude > 90 would let NaN through
        if (!(latitude >= -90 && latitude <= 90)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90, got " + latitude);
        }
        if (!(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180, got " + longitude);
        }
    }

    /** As a bird flies, not along the streets. This formula is called haversine. */
    public double metersTo(Coordinates other) {
        double latitudeStep = Math.toRadians(other.latitude - latitude);
        double longitudeStep = Math.toRadians(other.longitude - longitude);
        // One degree of longitude gets shorter towards the poles, the cosines correct that
        double a = Math.pow(Math.sin(latitudeStep / 2), 2)
                + Math.cos(Math.toRadians(latitude))
                        * Math.cos(Math.toRadians(other.latitude))
                        * Math.pow(Math.sin(longitudeStep / 2), 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(a));
    }
}
