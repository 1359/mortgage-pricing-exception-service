package com.mortgage.pricing;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PricingExceptionServiceTest {

    private MortgageApplicationRepository mortgageRepository;
    private PricingExceptionRequestRepository requestRepository;
    private PricingExceptionRevisionRepository revisionRepository;

    private PricingExceptionService service;

    @BeforeEach
    void setUp() {

        mortgageRepository =
                mock(MortgageApplicationRepository.class);

        requestRepository =
                mock(PricingExceptionRequestRepository.class);

        revisionRepository =
                mock(PricingExceptionRevisionRepository.class);

        service = new PricingExceptionService(
                mortgageRepository,
                requestRepository,
                revisionRepository);
    }

    @Test
    void staleRevisionCannotBeApproved() {

        PricingExceptionRequest request =
                new PricingExceptionRequest(
                        null, "manager", "test-key");

        request.submit();
        request.decline("reviewer");
        request.startNewRevision();
        request.submit();

        when(requestRepository.findByIdForUpdate(request.getId()))
                .thenReturn(Optional.of(request));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.approvePricingException(
                        request.getId(), 1, "reviewer"));

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode());

        assertEquals(
                PricingExceptionStatus.PENDING,
                request.getStatus());

        assertEquals(2, request.getCurrentRevision());

        verifyNoInteractions(revisionRepository);
    }

    @Test
    void managerCannotApproveOwnRequest() {

        PricingExceptionRequest request =
                new PricingExceptionRequest(
                        null, "manager", "test-key");

        request.submit();

        when(requestRepository.findByIdForUpdate(request.getId()))
                .thenReturn(Optional.of(request));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.approvePricingException(
                        request.getId(), 1, "manager"));

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode());

        assertEquals(
                PricingExceptionStatus.PENDING,
                request.getStatus());

        verifyNoInteractions(revisionRepository);
    }

    @Test
    void invalidDiscountIsRejected() {

        CreatePricingExceptionRequest input =
                new CreatePricingExceptionRequest(
                        "APP-1001",
                        150,
                        "Test reason");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createPricingException(
                        input, "test-key", "manager"));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode());

        verifyNoInteractions(
                mortgageRepository,
                requestRepository,
                revisionRepository);
    }

    @Test
    void emptyReasonIsRejected() {

        CreatePricingExceptionRequest input =
                new CreatePricingExceptionRequest(
                        "APP-1001",
                        25,
                        " ");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createPricingException(
                        input, "test-key", "manager"));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode());

        verifyNoInteractions(
                mortgageRepository,
                requestRepository,
                revisionRepository);
    }

    @Test
    void emptyIdempotencyKeyIsRejected() {

        CreatePricingExceptionRequest input =
                new CreatePricingExceptionRequest(
                        "APP-1001",
                        25,
                        "Test reason");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createPricingException(
                        input, "", "manager"));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode());

        verifyNoInteractions(
                mortgageRepository,
                requestRepository,
                revisionRepository);
    }

    @Test
    void anotherManagerCannotSubmitRequest() {

        PricingExceptionRequest request =
                new PricingExceptionRequest(
                        null, "manager", "test-key");

        when(requestRepository.findByIdForUpdate(request.getId()))
                .thenReturn(Optional.of(request));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.submitPricingException(
                        request.getId(), "another-manager"));

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode());

        assertEquals(
                PricingExceptionStatus.DRAFT,
                request.getStatus());
    }

    @Test
    void unknownMortgageApplicationIsRejected() {

        CreatePricingExceptionRequest input =
                new CreatePricingExceptionRequest(
                        "APP-9999",
                        25,
                        "Test reason");

        when(requestRepository.findByIdempotencyKey("test-key"))
                .thenReturn(Optional.empty());

        when(mortgageRepository.findById("APP-9999"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createPricingException(
                        input, "test-key", "manager"));

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());

        verifyNoInteractions(revisionRepository);
    }

    @Test
    void unknownPricingExceptionIsRejected() {

        UUID id = UUID.randomUUID();

        when(requestRepository.findById(id))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getPricingException(id));

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());
    }
}