package com.fifteenminutecity.adapter.out.places.overpass;

import com.fifteenminutecity.config.OverpassProperties;
import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.Coordinates;
import com.fifteenminutecity.domain.model.Place;
import com.fifteenminutecity.domain.model.PlaceType;
import com.fifteenminutecity.domain.port.ExternalServiceException;
import com.fifteenminutecity.domain.port.PlacesPort;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Adapter: converts Overpass JSON into {@link Place} records. */
@Component
class OverpassPlacesAdapter implements PlacesPort {

    // Written by hand for now, the Builder replaces it in Stage 4.
    // Every tag here must also be in OsmTags, and the other way round

    // Answer in JSON, within 1200m of the point, whose tag is one of these
    // maxsize: 128 MiB. Without it Overpass reserves 512, and a busy server refuses us more often
    static final String QUERY = """
            [out:json][timeout:25][maxsize:134217728];
            (
              nwr(around:{around})["shop"~"^(supermarket|convenience|bakery)$"];
              nwr(around:{around})["amenity"~"^(marketplace|pharmacy|clinic|doctors|school|kindergarten)$"];
              nwr(around:{around})["amenity"~"^(cafe|restaurant|library|cinema|theatre)$"];
              nwr(around:{around})["leisure"~"^(park|playground|sports_centre|fitness_centre|swimming_pool)$"]["access"!~"^(private|no)$"];
              nwr(around:{around})["railway"~"^(station|halt|tram_stop)$"];
              nwr(around:{around})["highway"="bus_stop"];
              nwr(around:{around})["public_transport"="platform"];
            );
            out center;
            """;

    private final RestClient http;

    OverpassPlacesAdapter(RestClient.Builder builder, HttpClientSettings settings, OverpassProperties properties) {
        this.http = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, "fifteen-minute-city")
                // Searching for places is slow, so it may take longer than our other calls
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(settings.withReadTimeout(properties.readTimeout())))
                .build();
    }

    @Override
    public List<Place> findNearby(Coordinates center, int radiusMeters, Set<Category> categories) {
        return search(center, radiusMeters).stream()
                .map(OverpassPlacesAdapter::toPlace)
                .flatMap(Optional::stream)
                .filter(place -> categories.contains(place.category()))
                .toList();
    }

    private List<OverpassResponse.Element> search(Coordinates center, int radiusMeters) {
        String around = radiusMeters + "," + center.latitude() + "," + center.longitude();
        var form = new LinkedMultiValueMap<String, String>();
        form.add("data", QUERY.replace("{around}", around));
        try {
            OverpassResponse response = http.post()
                    .uri("/api/interpreter")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(OverpassResponse.class);
            if (response == null || response.failed()) {
                throw new RestClientException("Query failed: " + response);
            }
            return response.elements();
        } catch (RestClientException e) {
            // Never an empty list here: that would look like "there are no shops nearby"
            throw new ExternalServiceException("Overpass", e);
        }
    }

    /** Empty for an element we can't use. One bad element must not ruin the whole answer. */
    private static Optional<Place> toPlace(OverpassResponse.Element element) {
        Optional<PlaceType> type = OsmTags.toPlaceType(element.tags());
        Optional<Coordinates> coordinates = element.coordinates();
        if (type.isEmpty() || coordinates.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> name = Optional.ofNullable(element.tags().get("name"));
        return Optional.of(new Place(name, type.get(), coordinates.get()));
    }
}
