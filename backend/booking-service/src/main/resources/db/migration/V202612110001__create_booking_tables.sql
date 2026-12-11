-- booking-service tables (DD-0077 → DD-0089). EP05 (US-05-001 → US-05-016).
-- Sensitive snapshots (location_snapshot_enc, notes_enc, file_key_enc, issued_by_enc) use AES-256-GCM (EncryptedStringConverter).

CREATE SEQUENCE booking_code_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE shift_code_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE quotes (
    id                uuid         PRIMARY KEY,
    customer_id       uuid         NOT NULL,
    care_recipient_id uuid         NOT NULL,
    care_service_id   uuid         NOT NULL,
    booking_type      varchar(20)  NOT NULL CHECK (booking_type IN ('ONE_TIME', 'RECURRING', 'LONG_TERM', 'URGENT', 'HOSPITAL_SITTING')),
    policy_version    int          NOT NULL,
    request           jsonb        NOT NULL,
    breakdown         jsonb        NOT NULL,
    total_vnd         bigint       NOT NULL CHECK (total_vnd >= 0),
    expires_at        timestamptz  NOT NULL,
    used_at           timestamptz,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_quotes_customer ON quotes (customer_id, created_at DESC);

CREATE TABLE bookings (
    id                     uuid         PRIMARY KEY,
    booking_code           varchar(12)  NOT NULL UNIQUE,
    customer_id            uuid         NOT NULL,
    care_recipient_id      uuid         NOT NULL,
    care_service_id        uuid         NOT NULL,
    booking_type           varchar(20)  NOT NULL CHECK (booking_type IN ('ONE_TIME', 'RECURRING', 'LONG_TERM', 'URGENT', 'HOSPITAL_SITTING')),
    status                 varchar(20)  NOT NULL CHECK (status IN ('PENDING_PAYMENT', 'SEARCHING', 'CONFIRMED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'NO_MATCH')),
    policy_version         int          NOT NULL,
    quote_id               uuid         REFERENCES quotes (id),
    quote_breakdown        jsonb        NOT NULL,
    total_vnd              bigint       NOT NULL CHECK (total_vnd >= 0),
    promotion_code         varchar(30),
    ward_code              varchar(10)  NOT NULL,
    location_snapshot_enc  text         NOT NULL,
    notes_enc              text,
    channel                varchar(10)  NOT NULL CHECK (channel IN ('WEB', 'PHONE')),
    selected_caregiver_id  uuid,
    requires_medical_order boolean      NOT NULL DEFAULT false,
    payment_expires_at     timestamptz,
    created_by             uuid,
    updated_by             uuid,
    created_at             timestamptz  NOT NULL,
    updated_at             timestamptz  NOT NULL,
    version                bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_bookings_customer ON bookings (customer_id, created_at DESC);
CREATE INDEX ix_bookings_recipient ON bookings (care_recipient_id, created_at DESC);
CREATE INDEX ix_bookings_pending_expiry ON bookings (status, payment_expires_at) WHERE status = 'PENDING_PAYMENT';

CREATE TABLE shifts (
    id                  uuid         PRIMARY KEY,
    booking_id          uuid         NOT NULL REFERENCES bookings (id),
    shift_code          varchar(12)  NOT NULL UNIQUE,
    start_at            timestamptz  NOT NULL,
    end_at              timestamptz  NOT NULL,
    status              varchar(20)  NOT NULL CHECK (status IN ('SCHEDULED', 'ASSIGNED', 'EN_ROUTE', 'CHECKED_IN', 'CHECKED_OUT', 'COMPLETED', 'CANCELLED', 'NO_SHOW', 'REPLACED')),
    caregiver_id        uuid,
    backup_caregiver_id uuid,
    price_vnd           bigint       NOT NULL CHECK (price_vnd >= 0),
    extended_minutes    int          NOT NULL DEFAULT 0,
    reschedule_count    int          NOT NULL DEFAULT 0,
    cancelled_by        varchar(20),
    cancel_reason       text,
    hold_expires_at     timestamptz,
    reminded_24h_at     timestamptz,
    reminded_2h_at      timestamptz,
    created_by          uuid,
    updated_by          uuid,
    created_at          timestamptz  NOT NULL,
    updated_at          timestamptz  NOT NULL,
    version             bigint       NOT NULL DEFAULT 0,
    CONSTRAINT ck_shifts_time CHECK (end_at > start_at AND end_at <= start_at + interval '12 hours')
);
CREATE INDEX ix_shifts_booking ON shifts (booking_id, start_at);
CREATE INDEX ix_shifts_caregiver ON shifts (caregiver_id, start_at) WHERE caregiver_id IS NOT NULL;
CREATE INDEX ix_shifts_reminders ON shifts (status, start_at) WHERE status IN ('SCHEDULED', 'ASSIGNED');

CREATE TABLE recurrence_rules (
    id         uuid         PRIMARY KEY,
    booking_id uuid         NOT NULL UNIQUE REFERENCES bookings (id),
    rrule      varchar(255) NOT NULL,
    until_date date         NOT NULL,
    created_at timestamptz  NOT NULL,
    updated_at timestamptz  NOT NULL,
    version    bigint       NOT NULL DEFAULT 0
);

CREATE TABLE booking_status_history (
    id          uuid         PRIMARY KEY,
    booking_id  uuid         NOT NULL REFERENCES bookings (id),
    shift_id    uuid         REFERENCES shifts (id),
    from_status varchar(20),
    to_status   varchar(20)  NOT NULL,
    changed_by  uuid,
    reason      text,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    version     bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_booking_history_booking ON booking_status_history (booking_id, created_at);

CREATE TABLE waitlist_entries (
    id                uuid         PRIMARY KEY,
    customer_id       uuid         NOT NULL,
    care_recipient_id uuid         NOT NULL,
    care_service_id   uuid         NOT NULL,
    desired_from      timestamptz  NOT NULL,
    desired_to        timestamptz  NOT NULL,
    status            varchar(20)  NOT NULL CHECK (status IN ('WAITING', 'OFFERED', 'EXPIRED', 'CANCELLED')),
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_waitlist_customer ON waitlist_entries (customer_id, created_at DESC);

CREATE TABLE prescriptions (
    id            uuid         PRIMARY KEY,
    booking_id    uuid         NOT NULL REFERENCES bookings (id),
    file_key_enc  text         NOT NULL,
    issued_by_enc text,
    valid_until   date,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    version       bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_prescriptions_booking ON prescriptions (booking_id);

CREATE TABLE calendar_feed_tokens (
    id           uuid         PRIMARY KEY,
    caregiver_id uuid         NOT NULL,
    token_hash   char(64)     NOT NULL UNIQUE,
    revoked_at   timestamptz,
    created_at   timestamptz  NOT NULL,
    updated_at   timestamptz  NOT NULL,
    version      bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_calendar_feed_caregiver ON calendar_feed_tokens (caregiver_id);
