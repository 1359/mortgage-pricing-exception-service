package com.mortgage.pricing;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PricingAssessmentController {

    private final PricingAssessmentService assessmentService;

    public PricingAssessmentController(
            PricingAssessmentService assessmentService) {

        this.assessmentService = assessmentService;
    }

    @PostMapping("/pricing-assessments")
    public AssessmentResponse assess(
            @RequestBody AssessmentRequest request) {

        String assessment = assessmentService.assess(
                request.discountBps(),
                request.reason());

        return new AssessmentResponse(
                request.discountBps(),
                assessment,
                true);
    }

    public record AssessmentRequest(
            int discountBps,
            String reason) {
    }

    public record AssessmentResponse(
            int discountBps,
            String assessment,
            boolean advisoryOnly) {
    }
}