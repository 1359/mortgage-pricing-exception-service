package com.mortgage.pricing;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class PricingExceptionRevisionId implements Serializable {

    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @Column(name = "revision_number", nullable = false)
    private int revisionNumber;
}
