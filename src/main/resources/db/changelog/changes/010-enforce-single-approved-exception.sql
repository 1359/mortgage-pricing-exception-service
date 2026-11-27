CREATE UNIQUE INDEX uq_approved_exception_per_mortgage
ON pricing_exception_request (mortgage_application_id)
WHERE status = 'APPROVED';