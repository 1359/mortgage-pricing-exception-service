package com.mortgage.pricing;

import lombok.RequiredArgsConstructor;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PricingExceptionController {

    private final PricingExceptionService service;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/pricing-exceptions")
    public PricingExceptionResponse create(
            @RequestBody CreatePricingExceptionRequest input,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Principal principal) {

        return toResponse(service.createPricingException(
                input,
                idempotencyKey,
                principal.getName()));
    }

    @GetMapping("/pricing-exceptions")
    public List<PricingExceptionResponse> getAll() {

        return service.getAllPricingExceptions()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/pricing-exceptions/{id}")
    public PricingExceptionResponse get(@PathVariable UUID id) {

        return toResponse(service.getPricingException(id));
    }

    @PostMapping("/pricing-exceptions/{id}/submit")
    public PricingExceptionResponse submit(
            @PathVariable UUID id,
            Principal principal) {

        return toResponse(service.submitPricingException(
                id,
                principal.getName()));
    }

    @PostMapping("/pricing-exceptions/{id}/approve")
    public PricingExceptionResponse approve(
            @PathVariable UUID id,
            @RequestParam int expectedRevision,
            Principal principal) {

        return toResponse(service.approvePricingException(
                id,
                expectedRevision,
                principal.getName()));
    }

    @PostMapping("/pricing-exceptions/{id}/decline")
    public PricingExceptionResponse decline(
            @PathVariable UUID id,
            @RequestParam int expectedRevision,
            Principal principal) {

        return toResponse(service.declinePricingException(
                id,
                expectedRevision,
                principal.getName()));
    }

    @PostMapping("/pricing-exceptions/{id}/revise")
    public PricingExceptionResponse revise(
            @PathVariable UUID id,
            @RequestBody RevisePricingExceptionRequest input,
            Principal principal) {

        return toResponse(service.revisePricingException(
                id,
                input,
                principal.getName()));
    }

    @GetMapping("/pricing-exceptions/{id}/revisions")
    public List<PricingExceptionRevisionResponse> getRevisions(
            @PathVariable UUID id) {

        return service.getRevisionHistory(id)
                .stream()
                .map(revision -> new PricingExceptionRevisionResponse(
                        revision.getId().getRevisionNumber(),
                        revision.getDiscountBps(),
                        revision.getReason(),
                        revision.getCreatedBy(),
                        revision.getCreatedAt(),
                        revision.getDecisionStatus(),
                        revision.getReviewedBy(),
                        revision.getReviewedAt()))
                .toList();
    }

    @GetMapping("/mortgage-applications/{id}/approved-discount")
    public ApprovedDiscountResponse getApprovedDiscount(
            @PathVariable String id) {

        int discountBps = service.getApprovedDiscount(id);

        return new ApprovedDiscountResponse(id, discountBps);
    }

    private PricingExceptionResponse toResponse(
            PricingExceptionRequest request) {

        return new PricingExceptionResponse(
                request.getId(),
                request.getStatus(),
                request.getCurrentRevision(),
                request.getReviewedBy(),
                request.getReviewedAt(),
                request.getMortgageApplication().getId(),
                request.getRequestedBy());
    }
}