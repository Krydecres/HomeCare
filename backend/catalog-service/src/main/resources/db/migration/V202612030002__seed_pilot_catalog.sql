-- Seed pilot reference data for Quy Nhơn Nam, Gia Lai (OQ-005, OQ-008, OQ-018, OQ-041).

INSERT INTO skill_definitions (skill_code, name, requires_medical, created_at, updated_at, version) VALUES
    ('BASIC_ADL', 'Hỗ trợ sinh hoạt cá nhân & dinh dưỡng', false, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('VITAL_SIGNS', 'Theo dõi chỉ số sinh tồn cơ bản', false, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('DEMENTIA_CARE', 'Chăm sóc người suy giảm nhận thức / sa sút trí tuệ', false, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('HOSPITAL_COMPANION', 'Nuôi bệnh / hỗ trợ sinh hoạt tại bệnh viện', false, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('POST_OP_WOUND', 'Thay băng vết mổ & chăm sóc hậu phẫu', true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('TUBE_FEEDING', 'Chăm sóc ống sonde dạ dày / thông tiểu', true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('STROKE_REHAB', 'Tập vận động phục hồi chức năng sau đột quỵ', true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('NEWBORN_POSTPARTUM', 'Chăm sóc mẹ & trẻ sơ sinh (≤ 3 tháng)', true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0);

INSERT INTO service_areas (
    id, ward_code, province_code, province_name, name, status, center_lat, center_lng, radius_meters,
    boundary_geojson, emergency_suspension, created_at, updated_at, version
) VALUES
    ('01936000-0000-7000-8000-000000000001', 'GL-QNN', 'GL', 'Tỉnh Gia Lai', 'Phường Quy Nhơn Nam', 'ACTIVE',
     13.7580, 109.2190, 6000,
     '{"type":"Polygon","coordinates":[[[109.195,13.740],[109.240,13.740],[109.240,13.780],[109.195,13.780],[109.195,13.740]]]}',
     false, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000002', 'GL-QNB', 'GL', 'Tỉnh Gia Lai', 'Phường Quy Nhơn Bắc', 'COMING_SOON',
     13.7850, 109.2250, 5000, null, false, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000003', 'GL-QNT', 'GL', 'Tỉnh Gia Lai', 'Phường Quy Nhơn Tây', 'COMING_SOON',
     13.7600, 109.1800, 5000, null, false, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0);

INSERT INTO care_services (
    id, code, name, category, requires_medical, staff_type, min_level, required_skills, included_tasks, excluded_tasks,
    supplies_prepared_by, min_duration_hours, required_staff_count, requires_prescription, allowed_ward_codes,
    description, visible, created_at, updated_at, version
) VALUES
    ('01936000-0000-7000-8000-000000000101', 'ELDERLY_ADL', 'Chăm sóc sinh hoạt người cao tuổi tại nhà', 'ELDERLY',
     false, 'CARE_WORKER', 'C1', '["BASIC_ADL","VITAL_SIGNS"]'::jsonb,
     '["Vệ sinh cá nhân, tắm gội","Hỗ trợ ăn uống, nhắc uống thuốc đã chia sẵn","Trò chuyện, dìu đi lại an toàn"]'::jsonb,
     '["Không tiêm, không truyền dịch","Không thay băng vết mổ sâu","Không dọn vệ sinh toàn bộ nhà"]'::jsonb,
     'CUSTOMER', 4, 1, false, '["GL-QNN"]'::jsonb,
     'Hỗ trợ sinh hoạt hằng ngày, theo dõi an toàn và bầu bạn cùng người cao tuổi tại nhà.',
     true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000102', 'MEDICAL_POST_OP', 'Điều dưỡng chăm sóc y tế & hậu phẫu tại nhà', 'PATIENT',
     true, 'NURSE', 'C2', '["POST_OP_WOUND","VITAL_SIGNS"]'::jsonb,
     '["Thay băng vết mổ vô khuẩn","Theo dõi dấu hiệu sinh tồn","Thực hiện thuốc theo đúng y lệnh bác sĩ"]'::jsonb,
     '["Không kê đơn hoặc đổi thuốc","Không thực hiện thủ thuật ngoài y lệnh còn hiệu lực"]'::jsonb,
     'BOTH', 2, 1, true, '["GL-QNN"]'::jsonb,
     'Dành cho người bệnh sau xuất viện cần điều dưỡng có GPHN thuộc cơ sở y tế đối tác thực hiện theo y lệnh.',
     true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000103', 'MOTHER_BABY_POSTPARTUM', 'Chăm sóc mẹ & trẻ sơ sinh sau sinh', 'MOTHER_BABY',
     true, 'NURSE', 'C2', '["NEWBORN_POSTPARTUM","VITAL_SIGNS"]'::jsonb,
     '["Tắm bé chuẩn y khoa, vệ sinh rốn","Theo dõi vàng da, thân nhiệt, nhịp thở trẻ sơ sinh","Chăm sóc vết mổ/tầng sinh môn và hướng dẫn cho bú"]'::jsonb,
     '["Không nhận ca khi không có người lớn gia đình ở cùng","Không cho trẻ dùng thuốc ngoài y lệnh"]'::jsonb,
     'CUSTOMER', 4, 1, false, '["GL-QNN"]'::jsonb,
     'Hộ sinh / điều dưỡng chuyên khoa sản nhi chăm sóc mẹ và bé ≤ 3 tháng tuổi tại nhà.',
     true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000104', 'HOSPITAL_COMPANION_CARE', 'Trông bệnh & hỗ trợ sinh hoạt tại bệnh viện', 'HOSPITAL_SITTING',
     false, 'CARE_WORKER', 'C1', '["HOSPITAL_COMPANION","BASIC_ADL"]'::jsonb,
     '["Hỗ trợ ăn uống, vệ sinh tại giường bệnh","Theo dõi sát và báo ngay điều dưỡng trực khoa khi bất thường"]'::jsonb,
     '["Tuyệt đối không làm thủ thuật y tế thay nhân viên bệnh viện","Không tự ý chỉnh tốc độ dịch truyền/máy móc của khoa"]'::jsonb,
     'CUSTOMER', 12, 1, false, '["GL-QNN"]'::jsonb,
     'Nhân viên túc trực hỗ trợ sinh hoạt tại bệnh viện theo ca 12h/24h, tuân thủ nội quy khoa phòng.',
     true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0);

INSERT INTO service_prices (
    id, care_service_id, price_unit, caregiver_level, ward_code, price_vnd, effective_from, effective_to,
    created_at, updated_at, version
) VALUES
    ('01936000-0000-7000-8000-000000000201', '01936000-0000-7000-8000-000000000101', 'HOUR', 'C1', 'GL-QNN', 95000, '2026-01-01', null, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000202', '01936000-0000-7000-8000-000000000101', 'SHIFT_12H', 'C1', 'GL-QNN', 950000, '2026-01-01', null, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000203', '01936000-0000-7000-8000-000000000102', 'HOUR', 'C2', 'GL-QNN', 165000, '2026-01-01', null, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000204', '01936000-0000-7000-8000-000000000103', 'HOUR', 'C2', 'GL-QNN', 150000, '2026-01-01', null, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000205', '01936000-0000-7000-8000-000000000104', 'SHIFT_12H', 'C1', 'GL-QNN', 650000, '2026-01-01', null, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000206', '01936000-0000-7000-8000-000000000104', 'SHIFT_24H', 'C1', 'GL-QNN', 1250000, '2026-01-01', null, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0);

INSERT INTO surcharges (
    id, surcharge_type, rate_bps, flat_amount_vnd, rule, active, created_at, updated_at, version
) VALUES
    ('01936000-0000-7000-8000-000000000301', 'NIGHT', 2000, 0, '{"startHour":22,"endHour":6}'::jsonb, true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000302', 'WEEKEND', 1000, 0, '{"days":["SATURDAY","SUNDAY"]}'::jsonb, true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000303', 'HOLIDAY', 5000, 0, '{"dates":["2026-01-01","2026-02-17","2026-02-18","2026-02-19","2026-04-30","2026-05-01","2026-09-02"]}'::jsonb, true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000304', 'URGENT', 2500, 0, '{"leadTimeHoursUnder":4}'::jsonb, true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0);

INSERT INTO service_packages (
    id, code, name, care_service_id, session_count, hours_per_session, validity_days, discount_bps,
    payment_cycle, refund_policy_note, visible, created_at, updated_at, version
) VALUES
    ('01936000-0000-7000-8000-000000000401', 'PKG_ELDERLY_10', 'Gói 10 buổi chăm sóc người cao tuổi (30 ngày)',
     '01936000-0000-7000-8000-000000000101', 10, 4, 30, 1000, 'PREPAID',
     'Hoàn phần buổi chưa dùng theo giá lẻ niêm yết khi hủy gói trước hạn.', true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0),
    ('01936000-0000-7000-8000-000000000402', 'PKG_POSTPARTUM_30', 'Gói 20 buổi chăm sóc mẹ & bé tháng đầu',
     '01936000-0000-7000-8000-000000000103', 20, 4, 35, 1500, 'WEEKLY',
     'Thanh toán theo tuần hoặc trả trước; hoàn 100% buổi chưa dùng nếu mẹ/bé nhập viện.', true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0);

INSERT INTO hospitals (
    id, code, name, ward_code, address, latitude, longitude, geofence_radius_m, visiting_hours, notes, visible,
    created_at, updated_at, version
) VALUES
    ('01936000-0000-7000-8000-000000000501', 'BV-DK-QUYNHON', 'Bệnh viện Đa khoa Tỉnh Gia Lai – Cơ sở Quy Nhơn',
     'GL-QNN', '106 Nguyễn Huệ, Phường Quy Nhơn Nam, Tỉnh Gia Lai', 13.7695, 109.2286, 300,
     '06:00–07:30, 11:30–13:30, 17:00–21:00 (1 người nuôi bệnh có thẻ khoa cấp 24/24)',
     'Người nhà đăng ký thẻ người nuôi bệnh tại quầy hành chính khoa; nhân viên chỉ hỗ trợ sinh hoạt.',
     true, '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0);

INSERT INTO policy_versions (
    id, policy_version, cancel_rules, commission_bps_by_level, default_hospital_share_bps, platform_fee_vnd,
    no_show_fee_vnd, payout_hold_hours, operational_params, effective_from, status, created_by, change_note,
    created_at, updated_at, version
) VALUES (
    '01936000-0000-7000-8000-000000000601', 1,
    '{"moreThan24hRefundBps":10000,"between4And24hRefundBps":7000,"under4hRefundBps":5000,"hospitalizedOrDeceasedRefundBps":10000}'::jsonb,
    '{"C1":2500,"C2":2200,"C3":2000,"C4":1800,"C5":1500}'::jsonb,
    500, 10000, 100000, 24,
    '{"maxShiftHours":12,"matchingRadiusKm":10,"offerTimeoutMinutes":15,"reputationMinThreshold":70}'::jsonb,
    '2026-11-24T00:00:00Z', 'ACTIVE', 'system', 'Chính sách khởi tạo theo OQ-005, OQ-008, OQ-041',
    '2026-11-24T00:00:00Z', '2026-11-24T00:00:00Z', 0
);
