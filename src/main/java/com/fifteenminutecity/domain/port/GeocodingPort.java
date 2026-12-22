package com.fifteenminutecity.domain.port;

import com.fifteenminutecity.domain.model.GeocodedLocation;
import java.util.Optional;

/** Turns an address into a point on the map. */
public interface GeocodingPort {

    /** Empty when the address was not found. */
    Optional<GeocodedLocation> findByAddress(String address);
}
