--liquibase formatted sql

--changeset ava:006-insert-second-demo-request
INSERT INTO mortgage_application (
    id, applicant_name, principal_amount, currency,
    term_months, standard_rate_bps, manager_username
) VALUES (
    'APP-1002', 'Sam Taylor (fictional)', 240000.00, 'EUR',
    360, 475, 'manager'
);

INSERT INTO pricing_exception_request (
    id, mortgage_application_id, requested_by,
    status, current_revision
) VALUES (
    '00000000-0000-0000-0000-000000000002',
    'APP-1002', 'manager', 'DRAFT', 1
);

INSERT INTO pricing_exception_revision (
    request_id, revision_number, discount_bps,
    reason, created_by
) VALUES (
    '00000000-0000-0000-0000-000000000002',
    1, 15,
    'Demo: initial request for a 15 bps discount.',
    'manager'
);