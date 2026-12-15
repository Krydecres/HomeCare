-- review-service domain tables (DD-0129 → DD-0132; EP12 US-12-001 → 007).

CREATE TABLE completed_shifts (
    id                   uuid        PRIMARY KEY,
    shift_id             uuid        NOT NULL UNIQUE,
    booking_id           uuid,
    customer_account_id  uuid,
    caregiver_id         uuid        NOT NULL,
    caregiver_account_id uuid,
    completed_at         timestamptz NOT NULL,
    ward_code            varchar(10),
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL,
    version              bigint      NOT NULL DEFAULT 0
);

CREATE TABLE reviews (
    id                      uuid        PRIMARY KEY,
    shift_id                uuid        NOT NULL,
    reviewer_account_id     uuid        NOT NULL,
    reviewer_display_masked varchar(60) NOT NULL,
    target_type             varchar(15) NOT NULL CHECK (target_type IN ('CAREGIVER', 'CUSTOMER')),
    target_id               uuid        NOT NULL,
    rating                  smallint    NOT NULL CHECK (rating >= 1 AND rating <= 5),
    punctuality_rating      smallint    CHECK (punctuality_rating IS NULL OR (punctuality_rating >= 1 AND punctuality_rating <= 5)),
    skill_rating            smallint    CHECK (skill_rating IS NULL OR (skill_rating >= 1 AND skill_rating <= 5)),
    attitude_rating         smallint    CHECK (attitude_rating IS NULL OR (attitude_rating >= 1 AND attitude_rating <= 5)),
    hygiene_rating          smallint    CHECK (hygiene_rating IS NULL OR (hygiene_rating >= 1 AND hygiene_rating <= 5)),
    low_rating_reasons      jsonb       NOT NULL DEFAULT '[]'::jsonb,
    condition_mismatch      boolean     NOT NULL DEFAULT false,
    safety_flags            jsonb       NOT NULL DEFAULT '[]'::jsonb,
    comment                 text,
    status                  varchar(20) NOT NULL CHECK (status IN ('PUBLISHED', 'PENDING_MODERATION', 'HIDDEN')),
    reported_by_caregiver   boolean     NOT NULL DEFAULT false,
    report_reason           text,
    anomaly_flagged         boolean     NOT NULL DEFAULT false,
    moderation_note         text,
    moderated_by            uuid,
    moderated_at            timestamptz,
    device_fingerprint_hash char(64),
    created_at              timestamptz NOT NULL,
    updated_at              timestamptz NOT NULL,
    version                 bigint      NOT NULL DEFAULT 0,
    CONSTRAINT ux_reviews_shift_reviewer UNIQUE (shift_id, reviewer_account_id)
);
CREATE INDEX ix_reviews_target ON reviews (target_type, target_id, status);

CREATE TABLE complaints (
    id                         uuid        PRIMARY KEY,
    shift_id                   uuid,
    complainant_account_id     uuid        NOT NULL,
    target_caregiver_id        uuid,
    category                   varchar(30) NOT NULL CHECK (category IN (
                                   'QUALITY', 'LATE', 'ATTITUDE', 'PROPERTY_LOSS', 'SAFETY', 'EXTRA_CHARGE', 'OFF_PLATFORM_DEAL')),
    description_enc            text        NOT NULL,
    evidence_keys              jsonb       NOT NULL DEFAULT '[]'::jsonb,
    status                     varchar(20) NOT NULL CHECK (status IN (
                                   'OPEN', 'AWAITING_RESPONSE', 'IN_DISPUTE', 'RESOLVED', 'REJECTED')),
    priority                   varchar(10) NOT NULL CHECK (priority IN ('NORMAL', 'HIGH', 'URGENT')),
    sla_due_at                 timestamptz NOT NULL,
    caregiver_response_due_at  timestamptz,
    responses                  jsonb       NOT NULL DEFAULT '[]'::jsonb,
    off_platform_strike_number smallint,
    reward_voucher_eligible    boolean     NOT NULL DEFAULT false,
    assignee_id                uuid,
    created_at                 timestamptz NOT NULL,
    updated_at                 timestamptz NOT NULL,
    version                    bigint      NOT NULL DEFAULT 0
);
CREATE INDEX ix_complaints_complainant ON complaints (complainant_account_id, created_at DESC);
CREATE INDEX ix_complaints_status ON complaints (status, priority);

CREATE TABLE disputes (
    id                 uuid        PRIMARY KEY,
    complaint_id       uuid        NOT NULL UNIQUE REFERENCES complaints (id),
    shift_id           uuid,
    amount_vnd         bigint      NOT NULL DEFAULT 0 CHECK (amount_vnd >= 0),
    decision           varchar(20) NOT NULL CHECK (decision IN (
                           'REJECTED', 'PARTIAL_REFUND', 'FULL_REFUND', 'WARNING', 'SUSPEND', 'REVOKE')),
    decision_note      text        NOT NULL,
    resolved_by        uuid        NOT NULL,
    resolved_at        timestamptz NOT NULL,
    customer_appealed  boolean     NOT NULL DEFAULT false,
    caregiver_appealed boolean     NOT NULL DEFAULT false,
    appeal_note        text,
    created_at         timestamptz NOT NULL,
    updated_at         timestamptz NOT NULL,
    version            bigint      NOT NULL DEFAULT 0
);

CREATE TABLE reputation_scores (
    caregiver_id            uuid           PRIMARY KEY,
    score                   numeric(5, 2)  NOT NULL DEFAULT 85.00,
    components              jsonb          NOT NULL DEFAULT '{}'::jsonb,
    history                 jsonb          NOT NULL DEFAULT '[]'::jsonb,
    below_threshold_warning boolean        NOT NULL DEFAULT false,
    updated_at              timestamptz    NOT NULL,
    version                 bigint         NOT NULL DEFAULT 0
);
