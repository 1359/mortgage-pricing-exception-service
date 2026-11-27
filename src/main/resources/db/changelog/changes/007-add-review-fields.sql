--liquibase formatted sql

---changeset mortgage:007-add-review-fields
ALTER TABLE pricing_exception_request
ADD COLUMN reviewed_by VARCHAR(100),
ADD COLUMN reviewed_at TIMESTAMP WITH TIME ZONE;