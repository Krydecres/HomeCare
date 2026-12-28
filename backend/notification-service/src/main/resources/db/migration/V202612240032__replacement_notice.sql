INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'REPLACEMENT_SEARCH_STARTED', channel, 'vi', 'Thay đổi nhân viên chăm sóc',
       'HomeCare đang tìm nhân viên thay thế cho ca {{shiftTime}}. Bạn sẽ nhận thông báo khi có người nhận ca.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS channels(channel);
