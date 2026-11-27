--liquibase formatted sql

--changeset ava:002-insert-demo-mortgage
INSERT INTO mortgage_application (
    id,
    applicant_name,
    principal_amount,
    currency,
    term_months,
    standard_rate_bps,
    manager_username
) VALUES (
    'APP-1001',
    'Alex Morgan (fictional)',
    300000.00,
    'EUR',
    300,
    450,
    'manager'
);