package com.fifteenminutecity.domain.port;

import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.NearestPlace;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.ReachableZone;
import com.fifteenminutecity.domain.model.TravelMode;
import java.time.Duration;
import java.util.List;

/** Knows the streets: what can be reached, and how long it takes. */
public interface RoutingPort {

    ReachableZone findReachableZone(Coordinates start, TravelMode mode, Duration timeLimit);

    /** Measures the way to each place, in any order. Places with no way to them are left out. */
    List<NearestPlace> measure(Coordinates start, TravelMode mode, List<Place> places);
}
