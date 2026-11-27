package com.mortgage.pricing;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MortgageApplicationController {

    private final MortgageApplicationService service;

    public MortgageApplicationController(
            MortgageApplicationService service) {
        this.service = service;
    }

    @GetMapping("/mortgage-applications")
    public List<MortgageApplication> findAll() {
        return service.findAll();
    }
}