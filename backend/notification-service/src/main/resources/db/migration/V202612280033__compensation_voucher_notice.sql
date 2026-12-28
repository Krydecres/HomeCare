INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), 'COMPENSATION_VOUCHER', channel, 'vi', 'Voucher bồi thường',
       'Chúng tôi chưa tìm được nhân viên thay thế. Bạn được tặng voucher {{voucherCode}} trị giá {{voucherAmount}}đ cho lần đặt ca sau.',
       1, now(), now()
FROM (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS channels(channel);
