-- US-15-009: Demo wallets, reconciliation exceptions and partner hospital settlement rows (profile=demo only, fake data).
INSERT INTO wallets (
    id, owner_type, owner_id, pending_vnd, available_vnd, created_at, updated_at, version
)
VALUES
    ('88880000-0000-7000-8000-000000000001', 'CAREGIVER', '44440000-0000-7000-8000-000000000001', 394000, 1250000, now(), now(), 0),
    ('88880000-0000-7000-8000-000000000002', 'PARTNER_ORG', '99990000-0000-7000-8000-000000000001', 0, 2500000, now(), now(), 0)
ON CONFLICT (owner_type, owner_id) DO NOTHING;

INSERT INTO reconciliation_exceptions (
    id, run_date, source, exception_type, external_ref, diff_vnd, status, created_at, updated_at, version
)
VALUES (
    'aaaa0000-0000-7000-8000-000000000001',
    '2026-12-11',
    'VNPAY',
    'AMOUNT_MISMATCH',
    'HC-DEMO-EX01',
    10000,
    'OPEN',
    now(),
    now(),
    0
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO partner_settlements (
    id, partner_org_id, period, total_shifts, share_vnd, status, created_at, updated_at, version
)
VALUES (
    'bbbb0000-0000-7000-8000-000000000001',
    '99990000-0000-7000-8000-000000000001',
    '2026-12',
    12,
    450000,
    'OPEN',
    now(),
    now(),
    0
)
ON CONFLICT (partner_org_id, period) DO NOTHING;
