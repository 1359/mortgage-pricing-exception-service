
package com.mortgage.pricing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class PricingExceptionService {

    private final MortgageApplicationRepository mortgageRepository;
    private final PricingExceptionRequestRepository requestRepository;
    private final PricingExceptionRevisionRepository revisionRepository;

    public PricingExceptionRequest createPricingException(
            CreatePricingExceptionRequest input,
            String idempotencyKey,
            String username) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency key must not be empty");
        }

        if (idempotencyKey.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency key must not exceed 100 characters");
        }

        if (input.mortgageApplicationId() == null
                || input.mortgageApplicationId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mortgage application ID must not be empty");
        }

        validateInput(input.discountBps(), input.reason());

        // Lock 1: Prevent duplicate request creation
        requestRepository.lockIdempotencyKey(idempotencyKey);

        Optional<PricingExceptionRequest> existingRequest =
                requestRepository.findByIdempotencyKey(idempotencyKey);

        if (existingRequest.isPresent()) {

            PricingExceptionRequest previousRequest =
                    existingRequest.get();

            if (!previousRequest.getRequestedBy().equals(username)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used");
            }

            PricingExceptionRevisionId revisionId =
                    new PricingExceptionRevisionId(
                            previousRequest.getId(), 1);

            PricingExceptionRevision firstRevision =
                    revisionRepository.findById(revisionId)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Revision not found"));

            if (firstRevision.getDiscountBps() != input.discountBps()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used with different input");
            }

            if (!firstRevision.getReason().equals(input.reason())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used with different input");
            }

            String oldId = previousRequest
                    .getMortgageApplication().getId();

            String newId = input.mortgageApplicationId();

            if (!oldId.equals(newId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used with different input");
            }

            return previousRequest;
        }

        MortgageApplication mortgage =
                mortgageRepository.findById(input.mortgageApplicationId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Mortgage application not found"));

        if (!mortgage.getManagerUsername().equals(username)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Mortgage application belongs to another manager");
        }

        PricingExceptionRequest request =
                new PricingExceptionRequest(
                        mortgage,
                        username,
                        idempotencyKey);

        requestRepository.save(request);

        PricingExceptionRevision revision =
                new PricingExceptionRevision(
                        request,
                        1,
                        input.discountBps(),
                        input.reason(),
                        username);

        revisionRepository.save(revision);

        return request;
    }

    @Transactional(readOnly = true)
    public List<PricingExceptionRequest> getAllPricingExceptions() {

        return requestRepository.findAll();
    }

    // Read an existing request without a write lock
    public PricingExceptionRequest getPricingException(UUID id) {

        return requestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pricing exception not found"));
    }

    // Lock 2: Prevent concurrent modifications
    private PricingExceptionRequest getPricingExceptionForUpdate(UUID id) {

        return requestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pricing exception not found"));
    }

    public PricingExceptionRequest submitPricingException(
            UUID id,
            String username) {

        PricingExceptionRequest request =
                getPricingExceptionForUpdate(id);

        validateOwnership(request, username);

        try {
            request.submit();

        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage(),
                    e);
        }

        return request;
    }

    public PricingExceptionRequest approvePricingException(
            UUID id,
            int expectedRevision,
            String username) {

        PricingExceptionRequest request =
                getPricingExceptionForUpdate(id);

        validateReviewer(request, username);
        validateExpectedRevision(request, expectedRevision);

        PricingExceptionRevision revision =
                getCurrentRevision(request);

        try {
            request.approve(username);

            revision.recordDecision(
                    PricingExceptionStatus.APPROVED,
                    username);

            requestRepository.flush();

        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage(),
                    e);

        } catch (DataIntegrityViolationException e) {

            if (e.getMostSpecificCause().getMessage() != null
                    && e.getMostSpecificCause().getMessage()
                            .contains("uq_approved_exception_per_mortgage")) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This mortgage application already has an approved pricing exception.",
                        e);
            }

            throw e;
        }

        return request;
    }

    public PricingExceptionRequest declinePricingException(
            UUID id,
            int expectedRevision,
            String username) {

        PricingExceptionRequest request =
                getPricingExceptionForUpdate(id);

        validateReviewer(request, username);
        validateExpectedRevision(request, expectedRevision);

        PricingExceptionRevision revision =
                getCurrentRevision(request);

        try {
            request.decline(username);

            revision.recordDecision(
                    PricingExceptionStatus.DECLINED,
                    username);

        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage(),
                    e);
        }

        return request;
    }

    public PricingExceptionRequest revisePricingException(
            UUID id,
            RevisePricingExceptionRequest input,
            String username) {

        validateInput(input.discountBps(), input.reason());

        PricingExceptionRequest request =
                getPricingExceptionForUpdate(id);

        validateOwnership(request, username);

        try {
            request.startNewRevision();

        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage(),
                    e);
        }

        PricingExceptionRevision revision =
                new PricingExceptionRevision(
                        request,
                        request.getCurrentRevision(),
                        input.discountBps(),
                        input.reason(),
                        username);

        revisionRepository.save(revision);

        return request;
    }

    public List<PricingExceptionRevision> getRevisionHistory(UUID id) {

        getPricingException(id);

        return revisionRepository
                .findByRequestIdOrderByIdRevisionNumberAsc(id);
    }

    public List<PricingExceptionRequest> getApprovedRequests(
            String mortgageApplicationId) {

        return requestRepository
                .findByMortgageApplicationIdAndStatus(
                        mortgageApplicationId,
                        PricingExceptionStatus.APPROVED);
    }

    private PricingExceptionRevision getCurrentRevision(
            PricingExceptionRequest request) {

        PricingExceptionRevisionId revisionId =
                new PricingExceptionRevisionId(
                        request.getId(),
                        request.getCurrentRevision());

        return revisionRepository.findById(revisionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Revision not found"));
    }

    public int getApprovedDiscount(String mortgageApplicationId) {

        if (!mortgageRepository.existsById(mortgageApplicationId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Mortgage application not found");
        }

        List<PricingExceptionRequest> requests =
                getApprovedRequests(mortgageApplicationId);

        if (requests.isEmpty()) {
            return 0;
        }

        if (requests.size() > 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Multiple approved pricing exceptions");
        }

        PricingExceptionRequest request = requests.get(0);

        return getCurrentRevision(request).getDiscountBps();
    }

    private void validateOwnership(
            PricingExceptionRequest request,
            String username) {

        if (!request.getRequestedBy().equals(username)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Request belongs to another manager");
        }
    }

    private void validateReviewer(
            PricingExceptionRequest request,
            String username) {

        if (request.getRequestedBy().equals(username)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Users cannot review their own requests");
        }
    }

    private void validateExpectedRevision(
            PricingExceptionRequest request,
            int expectedRevision) {

        if (expectedRevision != request.getCurrentRevision()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Request revision has changed");
        }
    }

    private void validateInput(int discountBps, String reason) {

        if (discountBps < 1 || discountBps > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Discount must be between 1 and 100 bps");
        }

        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reason must not be empty");
        }

        if (reason.length() > 4000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reason must not exceed 4000 characters");
        }
    }
}
