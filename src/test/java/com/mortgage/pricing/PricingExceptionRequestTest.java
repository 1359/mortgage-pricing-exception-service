package com.mortgage.pricing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PricingExceptionRequestTest {

    private PricingExceptionRequest request;

    @BeforeEach
    void setUp() {
        request = new PricingExceptionRequest(
                null,
                "manager",
                "test-idempotency-key");
    }

    @Test
    void newRequestShouldBeDraft() {

        assertEquals(
                PricingExceptionStatus.DRAFT,
                request.getStatus());

        assertEquals(1, request.getCurrentRevision());
        assertEquals("manager", request.getRequestedBy());
        assertNotNull(request.getId());
        assertNotNull(request.getCreatedAt());
        assertNull(request.getReviewedBy());
        assertNull(request.getReviewedAt());
    }

    @Test
    void draftRequestCanBeSubmitted() {

        request.submit();

        assertEquals(
                PricingExceptionStatus.PENDING,
                request.getStatus());
    }

    @Test
    void pendingRequestCanBeApproved() {

        request.submit();
        request.approve("reviewer");

        assertEquals(
                PricingExceptionStatus.APPROVED,
                request.getStatus());

        assertEquals("reviewer", request.getReviewedBy());
        assertNotNull(request.getReviewedAt());
    }

    @Test
    void pendingRequestCanBeDeclined() {

        request.submit();
        request.decline("reviewer");

        assertEquals(
                PricingExceptionStatus.DECLINED,
                request.getStatus());

        assertEquals("reviewer", request.getReviewedBy());
        assertNotNull(request.getReviewedAt());
    }

    @Test
    void declinedRequestCanBeRevised() {

        request.submit();
        request.decline("reviewer");
        request.startNewRevision();

        assertEquals(
                PricingExceptionStatus.DRAFT,
                request.getStatus());

        assertEquals(2, request.getCurrentRevision());
        assertNull(request.getReviewedBy());
        assertNull(request.getReviewedAt());
    }

    @Test
    void draftRequestCannotBeApproved() {

        assertThrows(
                IllegalStateException.class,
                () -> request.approve("reviewer"));

        assertEquals(
                PricingExceptionStatus.DRAFT,
                request.getStatus());
    }

    @Test
    void approvedRequestCannotBeRevised() {

        request.submit();
        request.approve("reviewer");

        assertThrows(
                IllegalStateException.class,
                request::startNewRevision);

        assertEquals(
                PricingExceptionStatus.APPROVED,
                request.getStatus());

        assertEquals(1, request.getCurrentRevision());
    }

    @Test
    void approvedRequestCannotBeApprovedAgain() {

        request.submit();
        request.approve("reviewer");

        assertThrows(
                IllegalStateException.class,
                () -> request.approve("another-reviewer"));

        assertEquals("reviewer", request.getReviewedBy());
    }

    @Test
    void pendingRequestCannotBeRevised() {

        request.submit();

        assertThrows(
                IllegalStateException.class,
                request::startNewRevision);

        assertEquals(1, request.getCurrentRevision());

        assertEquals(
                PricingExceptionStatus.PENDING,
                request.getStatus());
    }

    @Test
    void pendingRequestCannotBeSubmittedAgain() {

        request.submit();

        assertThrows(
                IllegalStateException.class,
                request::submit);
    }

    @Test
    void draftRequestCannotBeDeclined() {

        assertThrows(
                IllegalStateException.class,
                () -> request.decline("reviewer"));
    }
}