package com.fifteenminutecity.application;

import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.CategoryResult;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.model.TravelMode;
import java.time.Duration;
import java.util.Map;

/** An analysis without a score or a zone.
 * Every category the user asked for is present, even when nothing was found.
 **/
public record AddressPreview(
        GeocodedLocation location, TravelMode mode, Duration timeLimit,
        Map<Category, CategoryResult> results) {}
