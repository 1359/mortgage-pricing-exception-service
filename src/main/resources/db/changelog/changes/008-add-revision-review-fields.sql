--liquibase formatted sql

--changeset ava:008-add-revision-review-fields

ALTER TABLE pricing_exception_revision
ADD COLUMN decision_status VARCHAR(20)
    CHECK (decision_status IN ('APPROVED', 'DECLINED')),
ADD COLUMN reviewed_by VARCHAR(100),
ADD COLUMN reviewed_at TIMESTAMP WITH TIME ZONE;