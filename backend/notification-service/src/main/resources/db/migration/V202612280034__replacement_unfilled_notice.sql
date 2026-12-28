INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'REPLACEMENT_UNFILLED', channel, 'vi', 'Chưa tìm được nhân viên thay thế',
       'HomeCare chưa tìm được người thay cho ca của bạn. Tiền ca sẽ được hoàn. Bạn có thể chọn giờ khác, vào danh sách chờ hoặc gọi điều phối viên.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS channels(channel);
