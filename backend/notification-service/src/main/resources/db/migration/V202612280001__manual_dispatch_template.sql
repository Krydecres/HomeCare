INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'MANUAL_DISPATCH', c.channel, 'vi',
       'Cần điều phối ca thủ công', 'Một ca chưa tìm được nhân viên phù hợp. Mở danh sách ca để xử lý.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS c(channel);
