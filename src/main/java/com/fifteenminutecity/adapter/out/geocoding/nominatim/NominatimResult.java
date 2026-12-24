package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import com.fasterxml.jackson.annotation.JsonProperty;

/** One search result, exactly as Nominatim sends it. Fields we don't need are left out. */
record NominatimResult(
        String lat, String lon, @JsonProperty("display_name") String displayName, Address address) {

    /** Nominatim sends only the parts this address has. The fields for missing parts are null. */
    // JSON from Nominatim has an object inside an object, so copying its shape
    record Address(
            String city,
            String town,
            String village,
            @JsonProperty("city_district") String cityDistrict,
            String borough,
            String suburb) {}
}
