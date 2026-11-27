--liquibase formatted sql

--changeset ava:003-create-pricing-exception-request
CREATE TABLE pricing_exception_request (
    id UUID PRIMARY KEY,

    mortgage_application_id VARCHAR(50) NOT NULL
        REFERENCES mortgage_application(id),

    requested_by VARCHAR(100) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'DECLINED')),

    current_revision INTEGER NOT NULL DEFAULT 1
        CHECK (current_revision > 0),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP
);