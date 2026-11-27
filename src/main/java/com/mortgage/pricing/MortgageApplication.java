package com.mortgage.pricing;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "mortgage_application")
public class MortgageApplication {

    @Id
    private String id;

    @Column(name = "applicant_name", nullable = false)
    private String applicantName;

    @Column(name = "principal_amount", precision = 14, scale = 2,
            nullable = false)
    private BigDecimal principalAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Column(name = "standard_rate_bps", nullable = false)
    private int standardRateBps;

    @Column(name = "manager_username", nullable = false)
    private String managerUsername;

    protected MortgageApplication() {
    }

    public String getId() { return id; }
    public String getApplicantName() { return applicantName; }
    public BigDecimal getPrincipalAmount() { return principalAmount; }
    public String getCurrency() { return currency; }
    public int getTermMonths() { return termMonths; }
    public int getStandardRateBps() { return standardRateBps; }
    public String getManagerUsername() { return managerUsername; }
}