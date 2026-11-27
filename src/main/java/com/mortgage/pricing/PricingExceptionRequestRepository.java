
package com.mortgage.pricing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PricingExceptionRequestRepository
        extends JpaRepository<PricingExceptionRequest, UUID> {

    List<PricingExceptionRequest> findByMortgageApplicationIdAndStatus(
            String mortgageApplicationId,
            PricingExceptionStatus status);

    Optional<PricingExceptionRequest> findByIdempotencyKey(
            String idempotencyKey);

    // Prevent duplicate request creation
    @Query(value = """
            SELECT 1 FROM pg_advisory_xact_lock(hashtext(:key))
            """, nativeQuery = true)
    int lockIdempotencyKey(@Param("key") String key);

    // Prevent concurrent modifications of an existing request
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM PricingExceptionRequest r WHERE r.id = :id")
    Optional<PricingExceptionRequest> findByIdForUpdate(
            @Param("id") UUID id);
}
