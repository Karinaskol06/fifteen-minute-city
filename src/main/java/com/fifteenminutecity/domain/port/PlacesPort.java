package com.fifteenminutecity.domain.port;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.Place;
import java.util.List;
import java.util.Set;

/** Finds shops, parks, stops etc. around a point. */
public interface PlacesPort {

    List<Place> findNearby(Coordinates center, int radiusMeters, Set<Category> categories);
}
