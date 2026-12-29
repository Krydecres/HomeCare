INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'BOOKING_NO_MATCH', channel, 'vi', 'Chưa tìm được nhân viên cho ca',
       'HomeCare chưa tìm được nhân viên cho ca {{shiftTime}} của đơn {{bookingCode}}. Tiền ca sẽ được hoàn. Bạn có thể chọn giờ khác, vào danh sách chờ hoặc gọi điều phối viên.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS channels(channel);
