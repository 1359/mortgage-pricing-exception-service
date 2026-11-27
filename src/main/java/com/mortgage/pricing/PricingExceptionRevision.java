package com.mortgage.pricing;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "pricing_exception_revision")
public class PricingExceptionRevision {

    @EmbeddedId
    private PricingExceptionRevisionId id;

    @MapsId("requestId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private PricingExceptionRequest request;

    @Column(name = "discount_bps", nullable = false)
    private int discountBps;

    @Column(nullable = false, length = 4000)
    private String reason;

    @Column(name = "created_by", nullable = false, length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Enumerated(EnumType.STRING)

    @Column(name = "decision_status", length = 20)
    private PricingExceptionStatus decisionStatus;

    @Column(name = "reviewed_by", length = 100)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    public PricingExceptionRevision(
            PricingExceptionRequest request,
            int revisionNumber,
            int discountBps,
            String reason,
            String createdBy) {

        this.id = new PricingExceptionRevisionId(
                request.getId(), revisionNumber);
        this.request = request;
        this.discountBps = discountBps;
        this.reason = reason;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public void recordDecision(
            PricingExceptionStatus decisionStatus,
            String reviewerUsername) {

        if (decisionStatus != PricingExceptionStatus.APPROVED
                && decisionStatus != PricingExceptionStatus.DECLINED) {
            throw new IllegalArgumentException("Invalid decision status");
        }

        if (this.decisionStatus != null) {
            throw new IllegalStateException("Decision already recorded");
        }

        this.decisionStatus = decisionStatus;
        this.reviewedBy = reviewerUsername;
        this.reviewedAt = Instant.now();
    }
}
