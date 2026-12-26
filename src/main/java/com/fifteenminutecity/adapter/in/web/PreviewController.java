package com.fifteenminutecity.adapter.in.web;

import com.fifteenminutecity.application.AnalyzeAddressService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class PreviewController {

    private final AnalyzeAddressService service;

    PreviewController(AnalyzeAddressService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/preview")
    PreviewResponse preview(@RequestParam @NotBlank @Size(max = 200) String address) {
        return service.preview(address)
                .map(PreviewResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "This address was not found in Poland"));
    }
}
