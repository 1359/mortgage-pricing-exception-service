package com.mortgage.pricing;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
@Table(name = "pricing_exception_request")
public class PricingExceptionRequest {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mortgage_application_id", nullable = false)
    private MortgageApplication mortgageApplication;

    @Column(name = "requested_by", nullable = false, length = 100)
    private String requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PricingExceptionStatus status;

    @Column(name = "current_revision", nullable = false)
    private int currentRevision;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "reviewed_by", length = 100)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "idempotency_key", length = 100, unique = true)
    private String idempotencyKey;

    protected PricingExceptionRequest() {
    }

    public PricingExceptionRequest(
            MortgageApplication mortgageApplication,
            String requestedBy,String idempotencyKey) {
        this.id = UUID.randomUUID();
        this.mortgageApplication = mortgageApplication;
        this.requestedBy = requestedBy;
        this.status = PricingExceptionStatus.DRAFT;
        this.currentRevision = 1;
        this.createdAt = Instant.now();
        this.idempotencyKey=idempotencyKey;
    }

    public void submit() {
        if (this.status != PricingExceptionStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only DRAFT requests can be submitted");
        }

        this.status = PricingExceptionStatus.PENDING;
    }

    public void approve(String reviewerUsername) {
        if (this.status != PricingExceptionStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING requests can be approved");
        }

        this.status = PricingExceptionStatus.APPROVED;
        this.reviewedBy = reviewerUsername;
        this.reviewedAt = Instant.now();
    }

    public void decline(String reviewerUsername) {
        if (this.status != PricingExceptionStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING requests can be declined");
        }

        this.status = PricingExceptionStatus.DECLINED;
        this.reviewedBy = reviewerUsername;
        this.reviewedAt = Instant.now();

    }

    public void startNewRevision() {

        if (this.status != PricingExceptionStatus.DECLINED) {
            throw new IllegalStateException(
                    "Only DECLINED requests can be revised");
        }

        this.currentRevision++;
        this.status = PricingExceptionStatus.DRAFT;
        this.reviewedBy = null;
        this.reviewedAt = null;
    }
}