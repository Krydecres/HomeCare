INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'RECURRING_BACKUP_PROPOSED', channel, 'vi',
       'Đã giới thiệu nhân viên dự phòng',
       'Chuỗi ca {{bookingCode}} đã có nhân viên dự phòng được đề xuất từ ca đầu. Bạn có thể xem hồ sơ trong chi tiết ca. Nhân viên chính vẫn cần xác nhận từng ca.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH')) AS channels(channel);

INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'RECURRING_PRIMARY_LEFT', channel, 'vi',
       'Nhân viên chính rời chuỗi ca',
       'Nhân viên chính đã báo trước để rời chuỗi ca {{bookingCode}}. HomeCare đang ưu tiên nhân viên dự phòng cho các ca còn lại.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS channels(channel);
