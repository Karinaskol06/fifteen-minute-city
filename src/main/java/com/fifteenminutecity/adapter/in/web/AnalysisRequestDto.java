package com.fifteenminutecity.adapter.in.web;

import com.fifteenminutecity.application.AnalysisRequest;
import com.fifteenminutecity.domain.model.Category;
import com.fifteenminutecity.domain.model.TravelMode;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Set;

/** The JSON the user sends. Only the address is needed, a missing value is null here. */
@Schema(example = """
        {"address": "Narutowicza 10, Lublin", "mode": "WALK", "minutes": 15,
         "profile": "standard", "categories": ["GROCERIES", "GREEN_SPACE"]}""")
record AnalysisRequestDto(
        String address, TravelMode mode, Integer minutes, String profile, Set<Category> categories) {

    /** Gives the builder only what the user sent, so the defaults stay in one place: the builder. */
    AnalysisRequest toRequest() {
        // Starts the Builder
        AnalysisRequest.Builder builder = AnalysisRequest.builder(address);
        if (mode != null) {
            builder.mode(mode);
        }
        if (minutes != null) {
            builder.minutes(minutes);
        }
        if (profile != null) {
            builder.profile(profile);
        }
        if (categories != null) {
            builder.categories(categories);
        }
        return builder.build();
    }
}
