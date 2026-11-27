package com.mortgage.pricing;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PricingExceptionRevisionRepository extends JpaRepository<PricingExceptionRevision, PricingExceptionRevisionId>{
  List<PricingExceptionRevision> findByRequestIdOrderByIdRevisionNumberAsc(
        UUID requestId); 
       
}
