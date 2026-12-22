-- US-15-009: Demo quotes and waitlist sample rows for Quy Nhon Nam / Gia Lai (profile=demo only, no real PII).
INSERT INTO quotes (
    id, customer_id, care_recipient_id, care_service_id, booking_type, policy_version,
    request, breakdown, total_vnd, expires_at, used_at, created_at, updated_at, version
)
VALUES (
    '55550000-0000-7000-8000-000000000001',
    '11110000-0000-7000-8000-000000000001',
    '22220000-0000-7000-8000-000000000001',
    '01936000-0000-7000-8000-000000000101',
    'ONE_TIME',
    1,
    '{"wardCode":"GL-QNN","hours":4,"demo":true}'::jsonb,
    '[{"code":"BASE","label":"Chăm sóc sinh hoạt người cao tuổi (4 giờ)","amountVnd":480000},{"code":"PLATFORM_FEE","label":"Phí nền tảng","amountVnd":10000}]'::jsonb,
    490000,
    '2027-12-31T23:59:59Z',
    '2026-12-10T02:00:00Z',
    '2026-12-10T01:55:00Z',
    '2026-12-10T02:00:00Z',
    0
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO waitlist_entries (
    id, customer_id, care_recipient_id, care_service_id, desired_from, desired_to, status,
    preferred_ward_code, relax_gender_preference, accept_new_caregiver, notes, created_at, updated_at, version
)
VALUES (
    '55550000-0000-7000-8000-000000000099',
    '11110000-0000-7000-8000-000000000001',
    '22220000-0000-7000-8000-000000000001',
    '01936000-0000-7000-8000-000000000102',
    '2026-12-24T01:00:00Z',
    '2026-12-24T05:00:00Z',
    'WAITING',
    'GL-QNN',
    true,
    true,
    'Demo waitlist entry - Quy Nhon Nam',
    '2026-12-10T03:00:00Z',
    '2026-12-10T03:00:00Z',
    0
)
ON CONFLICT (id) DO NOTHING;
