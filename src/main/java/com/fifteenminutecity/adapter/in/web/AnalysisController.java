package com.fifteenminutecity.adapter.in.web;

import com.fifteenminutecity.application.AnalyzeAddressService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Find places using custom filters, like mode... */
@RestController
class AnalysisController {

    private final AnalyzeAddressService service;

    AnalysisController(AnalyzeAddressService service) {
        this.service = service;
    }

    // The same answer as the preview for now, the score comes later (will also save the analysis)
    @PostMapping("/api/v1/analyses")
    PreviewResponse analyze(@RequestBody AnalysisRequestDto body) {
        return service.preview(body.toRequest())
                // Transforms AddressPreview (from service) to PreviewResponse (for controller)
                .map(PreviewResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "This address was not found in Poland"));
    }
}
