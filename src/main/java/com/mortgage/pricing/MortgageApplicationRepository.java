package com.mortgage.pricing;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MortgageApplicationRepository
        extends JpaRepository<MortgageApplication, String> {
}