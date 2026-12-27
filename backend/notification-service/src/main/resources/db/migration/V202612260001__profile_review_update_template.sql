INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'PROFILE_REVIEW_UPDATE', c.channel, 'vi',
       'Cập nhật kiểm tra hồ sơ',
       'Hồ sơ của bạn có cập nhật. Mở ứng dụng để xem trạng thái và các mục cần bổ sung.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS c(channel);
