--liquibase formatted sql

--changeset ava:001-create-mortgage-application
CREATE TABLE mortgage_application (
    id VARCHAR(50) PRIMARY KEY,
    applicant_name VARCHAR(200) NOT NULL,
    principal_amount NUMERIC(14, 2) NOT NULL
        CHECK (principal_amount > 0),
    currency VARCHAR(3) NOT NULL,
    term_months INTEGER NOT NULL
        CHECK (term_months > 0),
    standard_rate_bps INTEGER NOT NULL
        CHECK (standard_rate_bps >= 0),
    manager_username VARCHAR(100) NOT NULL
);