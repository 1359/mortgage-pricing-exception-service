--liquibase formatted sql

--changeset ava:004-create-pricing-exception-revision
CREATE TABLE pricing_exception_revision (
    request_id UUID NOT NULL
        REFERENCES pricing_exception_request(id),

    revision_number INTEGER NOT NULL
        CHECK (revision_number > 0),

    discount_bps INTEGER NOT NULL
        CHECK (discount_bps BETWEEN 1 AND 100),

    reason VARCHAR(4000) NOT NULL
        CHECK (LENGTH(TRIM(reason)) > 0),

    created_by VARCHAR(100) NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (request_id, revision_number)
);