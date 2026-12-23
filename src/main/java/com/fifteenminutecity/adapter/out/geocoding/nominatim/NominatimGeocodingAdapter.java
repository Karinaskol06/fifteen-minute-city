package com.fifteenminutecity.adapter.out.geocoding.nominatim;

import com.fifteenminutecity.config.NominatimProperties;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.GeocodedLocation;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import com.fifteenminutecity.domain.port.GeocodingPort;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Adapter: converts Nominatim JSON into {@link GeocodedLocation}. */
@Component
class NominatimGeocodingAdapter implements GeocodingPort {

    private final RestClient http;

    NominatimGeocodingAdapter(RestClient.Builder builder, NominatimProperties properties) {
        this.http = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(
                        HttpHeaders.USER_AGENT, "fifteen-minute-city (contact: " + properties.contactEmail() + ")")
                .build();
    }

    @Override
    public Optional<GeocodedLocation> findByAddress(String address) {
        return search(address).stream().findFirst().map(NominatimGeocodingAdapter::toLocation);
    }

    private List<NominatimResult> search(String address) {
        try {
            List<NominatimResult> results = http.get()
                    .uri(uri -> uri.path("/search")
                            // Not the address itself: "+" would turn into a space, "{" would fail
                            .queryParam("q", "{address}")
                            .queryParam("format", "jsonv2")
                            .queryParam("countrycodes", "pl")
                            .queryParam("addressdetails", 1)
                            .queryParam("limit", 1)
                            .build(address))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (results == null) {
                throw new RestClientException("Empty body");
            }
            return results;
        } catch (RestClientException e) {
            // Never an empty list here: that would tell the user "address not found"
            throw new ExternalServiceException("Nominatim", e);
        }
    }

    private static GeocodedLocation toLocation(NominatimResult result) {
        NominatimResult.Address address = result.address();
        return new GeocodedLocation(
                new Coordinates(Double.parseDouble(result.lat()), Double.parseDouble(result.lon())),
                result.displayName(),
                firstPresent(address.cityDistrict(), address.borough(), address.suburb()),
                firstPresent(address.city(), address.town(), address.village()));
    }

    private static Optional<String> firstPresent(String... names) {
        return Stream.of(names).filter(Objects::nonNull).findFirst();
    }
}
