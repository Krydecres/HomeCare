INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'DOCUMENT_RENEWAL_DUE', c.channel, 'vi',
       'Sắp đến hạn cập nhật giấy tờ',
       'Giấy tờ trong hồ sơ của bạn cần được cập nhật trong {{daysRemaining}} ngày. Mở ứng dụng để nộp lại.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS c(channel);
