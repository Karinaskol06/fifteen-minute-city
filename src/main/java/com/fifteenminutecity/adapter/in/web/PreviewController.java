package com.fifteenminutecity.adapter.in.web;

import com.fifteenminutecity.application.AnalysisRequest;
import com.fifteenminutecity.application.AnalyzeAddressService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Find places, using only the address (without custom filters) */
@RestController
class PreviewController {

    private final AnalyzeAddressService service;

    PreviewController(AnalyzeAddressService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/preview")
    PreviewResponse preview(@RequestParam String address) {
        return service.preview(AnalysisRequest.builder(address).build())
                .map(PreviewResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "This address was not found in Poland"));
    }
}
