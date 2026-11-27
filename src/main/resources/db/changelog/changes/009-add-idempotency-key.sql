--liquibase formatted sql
--changeset ava:009-add-idempotency-key

ALTER TABLE pricing_exception_request
ADD COLUMN idempotency_key VARCHAR(100);

ALTER TABLE pricing_exception_request
ADD CONSTRAINT uq_idempotency_key
UNIQUE (idempotency_key);