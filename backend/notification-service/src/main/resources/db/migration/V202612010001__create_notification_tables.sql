-- notification-service tables (DD-0123 → DD-0128, DD-0145 → DD-0148). EP11, US-13-007.
-- No health data in any title/body (US-11-001: push text shows on the lock screen). Chat content is encrypted.

CREATE TABLE notifications (
    id                uuid          PRIMARY KEY,
    account_id        uuid          NOT NULL,
    notification_type varchar(40)   NOT NULL,
    title             varchar(150)  NOT NULL,
    body              text          NOT NULL,
    deep_link         varchar(255),
    source_event_id   uuid,
    read_at           timestamptz,
    created_at        timestamptz   NOT NULL,
    updated_at        timestamptz   NOT NULL,
    version           bigint        NOT NULL DEFAULT 0
);
CREATE INDEX ix_notifications_account ON notifications (account_id, created_at DESC);
CREATE INDEX ix_notifications_unread ON notifications (account_id) WHERE read_at IS NULL;
-- One notification per (event, account, type): a redelivered event never notifies twice (US-11-007).
CREATE UNIQUE INDEX ux_notifications_event ON notifications (source_event_id, account_id, notification_type)
    WHERE source_event_id IS NOT NULL;

CREATE TABLE notification_preferences (
    id                uuid         PRIMARY KEY,
    account_id        uuid         NOT NULL,
    notification_type varchar(40)  NOT NULL,
    enabled           boolean      NOT NULL,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0,
    CONSTRAINT ux_notification_preferences UNIQUE (account_id, notification_type)
);

CREATE TABLE delivery_attempts (
    id              uuid         PRIMARY KEY,
    notification_id uuid         NOT NULL REFERENCES notifications (id),
    channel         varchar(10)  NOT NULL CHECK (channel IN ('WEB_PUSH', 'EMAIL', 'SMS', 'IN_APP', 'WEBSOCKET')),
    status          varchar(10)  NOT NULL CHECK (status IN ('QUEUED', 'SENT', 'FAILED', 'SKIPPED')),
    attempt         smallint     NOT NULL DEFAULT 0,
    error_code      varchar(40),
    next_attempt_at timestamptz,
    sent_at         timestamptz,
    created_at      timestamptz  NOT NULL,
    updated_at      timestamptz  NOT NULL,
    version         bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_delivery_attempts_due ON delivery_attempts (next_attempt_at) WHERE status = 'QUEUED';
CREATE INDEX ix_delivery_attempts_notification ON delivery_attempts (notification_id);

CREATE TABLE notification_templates (
    id               uuid          PRIMARY KEY,
    template_code    varchar(50)   NOT NULL,
    channel          varchar(10)   NOT NULL CHECK (channel IN ('WEB_PUSH', 'EMAIL', 'SMS', 'IN_APP')),
    language         varchar(5)    NOT NULL,
    title_template   varchar(200)  NOT NULL,
    body_template    text          NOT NULL,
    template_version int           NOT NULL,
    created_by       uuid,
    created_at       timestamptz   NOT NULL,
    updated_at       timestamptz   NOT NULL,
    version          bigint        NOT NULL DEFAULT 0,
    CONSTRAINT ux_notification_templates UNIQUE (template_code, channel, language, template_version)
);

CREATE TABLE conversations (
    id                    uuid         PRIMARY KEY,
    shift_id              uuid         NOT NULL UNIQUE,
    booking_id            uuid,
    customer_account_id   uuid         NOT NULL,
    caregiver_account_id  uuid         NOT NULL,
    shift_start_at        timestamptz,
    shift_end_at          timestamptz,
    closed_at             timestamptz,
    created_at            timestamptz  NOT NULL,
    updated_at            timestamptz  NOT NULL,
    version               bigint       NOT NULL DEFAULT 0
);

CREATE TABLE messages (
    id                uuid         PRIMARY KEY,
    conversation_id   uuid         NOT NULL REFERENCES conversations (id),
    sender_account_id uuid         NOT NULL,
    content_enc       text,
    attachment_key    varchar(200),
    masked            boolean      NOT NULL DEFAULT false,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0,
    CONSTRAINT ck_messages_not_empty CHECK (content_enc IS NOT NULL OR attachment_key IS NOT NULL)
);
CREATE INDEX ix_messages_conversation ON messages (conversation_id, created_at DESC);

CREATE TABLE broadcasts (
    id              uuid          PRIMARY KEY,
    audience_filter jsonb         NOT NULL,
    title           varchar(150)  NOT NULL,
    body            text          NOT NULL,
    status          varchar(12)   NOT NULL CHECK (status IN ('SCHEDULED', 'SENT', 'CANCELLED')),
    scheduled_at    timestamptz   NOT NULL,
    sent_at         timestamptz,
    recipient_count int           NOT NULL DEFAULT 0,
    sent_count      int           NOT NULL DEFAULT 0,
    created_by      uuid,
    created_at      timestamptz   NOT NULL,
    updated_at      timestamptz   NOT NULL,
    version         bigint        NOT NULL DEFAULT 0
);
CREATE INDEX ix_broadcasts_due ON broadcasts (scheduled_at) WHERE status = 'SCHEDULED';

-- Audience read model for broadcasts (US-13-007): roles / ward / services per account, fed by events only.
CREATE TABLE recipient_profiles (
    account_id      uuid          PRIMARY KEY,
    roles           varchar(200)  NOT NULL DEFAULT '',
    ward_code       varchar(10),
    care_service_ids varchar(800) NOT NULL DEFAULT '',
    active          boolean       NOT NULL DEFAULT true,
    created_at      timestamptz   NOT NULL,
    updated_at      timestamptz   NOT NULL,
    version         bigint        NOT NULL DEFAULT 0
);

-- One-time links sent by SMS to emergency contacts without the app (US-11-006). Only the hash of the token is kept.
CREATE TABLE emergency_links (
    id               uuid          PRIMARY KEY,
    token_hash       char(64)      NOT NULL UNIQUE,
    reason           varchar(30)   NOT NULL,
    care_recipient_id uuid,
    message          varchar(300)  NOT NULL,
    hotline          varchar(20)   NOT NULL,
    expires_at       timestamptz   NOT NULL,
    used_at          timestamptz,
    created_at       timestamptz   NOT NULL,
    updated_at       timestamptz   NOT NULL,
    version          bigint        NOT NULL DEFAULT 0
);

-- WebSocket tickets already used (OQ-042): one-time use, rows kept until the ticket expires.
CREATE TABLE ws_ticket_uses (
    ticket_id  uuid         PRIMARY KEY,
    expires_at timestamptz  NOT NULL
);

-- VAPID key pair for Web Push when none is given by env (generated once, private key encrypted).
CREATE TABLE vapid_key_pairs (
    id              uuid         PRIMARY KEY,
    public_key      varchar(200) NOT NULL,
    private_key_enc text         NOT NULL,
    created_at      timestamptz  NOT NULL,
    updated_at      timestamptz  NOT NULL,
    version         bigint       NOT NULL DEFAULT 0
);

-- Default Vietnamese templates (US-11-005). {{var}} placeholders; never health data.
INSERT INTO notification_templates (id, template_code, channel, language, title_template, body_template,
                                    template_version, created_at, updated_at)
SELECT gen_random_uuid(), t.code, c.channel, 'vi', t.title, t.body, 1, now(), now()
FROM (VALUES
    ('BOOKING_CREATED', 'Đặt lịch thành công', 'Đơn {{bookingCode}} đã được tạo. HomeCare đang tìm nhân viên phù hợp.'),
    ('BOOKING_MATCHED', 'Đã có nhân viên nhận ca', 'Ca {{shiftTime}} đã có nhân viên nhận. Bạn có thể nhắn tin trong ứng dụng.'),
    ('BOOKING_CANCELLED', 'Đơn đã bị hủy', 'Đơn {{bookingCode}} đã được hủy.'),
    ('SHIFT_OFFER', 'Có ca mới phù hợp với bạn', 'Ca {{shiftTime}} đang chờ bạn nhận. Lời mời hết hạn sau ít phút.'),
    ('CAREGIVER_ON_THE_WAY', 'Nhân viên đang tới', 'Nhân viên đã bắt đầu di chuyển tới nơi chăm sóc.'),
    ('CHECKED_IN', 'Nhân viên đã bắt đầu ca', 'Nhân viên đã check-in lúc {{time}}.'),
    ('CHECKED_OUT', 'Ca chăm sóc đã kết thúc', 'Nhân viên đã check-out lúc {{time}}.'),
    ('CARE_REPORT_READY', 'Đã có báo cáo ca', 'Báo cáo ca chăm sóc đã sẵn sàng, mở ứng dụng để xem.'),
    ('VITAL_ALERT', 'Cần chú ý sức khỏe', 'Có chỉ số cần chú ý trong ca hôm nay. Mở ứng dụng để xem chi tiết.'),
    ('PAYMENT_SUCCEEDED', 'Thanh toán thành công', 'Đã nhận thanh toán {{amount}}.'),
    ('PAYMENT_FAILED', 'Thanh toán chưa thành công', 'Thanh toán chưa thành công, vui lòng thử lại.'),
    ('PAYMENT_REFUNDED', 'Đã hoàn tiền', 'HomeCare đã hoàn {{amount}} cho bạn.'),
    ('SOS', 'KHẨN CẤP – SOS', 'Có yêu cầu hỗ trợ khẩn cấp. Mở ứng dụng ngay.'),
    ('NO_SHOW', 'Nhân viên chưa đến', 'Nhân viên chưa có mặt đúng giờ. Điều phối viên đang xử lý.'),
    ('WELFARE_CHECK', 'Kiểm tra an toàn', 'HomeCare đang kiểm tra an toàn cho người thân của bạn.'),
    ('PROFILE_APPROVED', 'Hồ sơ đã được duyệt', 'Chúc mừng! Bạn đã có thể nhận ca trên HomeCare.'),
    ('NEW_MESSAGE', 'Tin nhắn mới', 'Bạn có tin nhắn mới trong ca {{shiftTime}}.'),
    ('NEW_LOGIN', 'Đăng nhập mới', 'Tài khoản vừa đăng nhập trên thiết bị mới. Nếu không phải bạn, hãy đổi mật khẩu.'),
    ('PASSWORD_CHANGED', 'Mật khẩu đã đổi', 'Mật khẩu tài khoản vừa được đặt lại.'),
    ('ACCOUNT_LOCKED', 'Tài khoản bị tạm khóa', 'Tài khoản của bạn đã bị tạm khóa. Liên hệ CSKH để được hỗ trợ.'),
    ('WELCOME', 'Chào mừng đến HomeCare', 'Cảm ơn bạn đã đăng ký HomeCare.'),
    ('BROADCAST', '{{title}}', '{{body}}')
) AS t(code, title, body)
CROSS JOIN (VALUES ('IN_APP'), ('WEB_PUSH'), ('EMAIL'), ('SMS')) AS c(channel);
