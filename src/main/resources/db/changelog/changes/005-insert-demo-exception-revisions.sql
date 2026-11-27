--liquibase formatted sql

--changeset ava:005-insert-demo-exception-revisions
INSERT INTO pricing_exception_request (
    id, mortgage_application_id, requested_by,
    status, current_revision
) VALUES (
    '00000000-0000-0000-0000-000000000001',
    'APP-1001',
    'manager',
    'DRAFT',
    2
);

INSERT INTO pricing_exception_revision (
    request_id, revision_number, discount_bps,
    reason, created_by
) VALUES
(
    '00000000-0000-0000-0000-000000000001',
    1,
    25,
    'Demo: initial request for a 25 bps discount.',
    'manager'
),
(
    '00000000-0000-0000-0000-000000000001',
    2,
    30,
    'Demo: revised request for a 30 bps discount.',
    'manager'
);