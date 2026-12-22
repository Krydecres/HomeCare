-- Demo seed for catalog-service (US-15-009, profile demo only): ensures at least 2 partner hospitals alongside pilot catalog.
INSERT INTO hospitals (
    id, code, name, ward_code, address, latitude, longitude, geofence_radius_m, visiting_hours, notes, visible,
    created_at, updated_at, version
) VALUES (
    '01936000-0000-7000-8000-000000000502',
    'BV-CHINHHINH-QN',
    'Bệnh viện Chỉnh hình & Phục hồi chức năng Quy Nhơn (Demo)',
    'GL-QNN',
    '02 Ngô Mây, Phường Quy Nhơn Nam, Tỉnh Gia Lai',
    13.7586,
    109.2189,
    300,
    '06:30-07:30, 11:30-13:30, 17:00-20:30 (1 người nuôi bệnh có thẻ khoa)',
    'Dữ liệu mẫu demo US-15-009; nhân viên chỉ hỗ trợ sinh hoạt, không thực hiện y lệnh nếu chưa đăng ký.',
    true,
    '2026-12-22T00:00:00Z',
    '2026-12-22T00:00:00Z',
    0
)
ON CONFLICT (id) DO NOTHING;
