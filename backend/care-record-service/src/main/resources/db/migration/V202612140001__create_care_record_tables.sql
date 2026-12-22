-- care-record-service: business tables (US-08-001→015, DD-0095→0108).
-- Schema care_record is created by infra/postgres/init (owner care_record_svc); Flyway runs with default-schema=care_record.

CREATE TABLE care_plans (
    care_recipient_id   uuid         NOT NULL,
    plan_version        int          NOT NULL DEFAULT 1,
    status              varchar(20)  NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE', 'SUPERSEDED', 'PROPOSED')),
    approved_by_customer_at timestamptz,
    created_at          timestamptz  NOT NULL,
    updated_at          timestamptz  NOT NULL,
    version             bigint       NOT NULL DEFAULT 0,
    PRIMARY KEY (care_recipient_id, plan_version)
);

CREATE TABLE care_tasks (
    id                uuid         PRIMARY KEY,
    care_plan_id      uuid         NOT NULL,
    care_plan_version int          NOT NULL,
    name              varchar(150) NOT NULL,
    scheduled_time    time         NOT NULL,
    required          boolean      NOT NULL DEFAULT true,
    instructions      text,
    requires_medical  boolean      NOT NULL DEFAULT false,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0,
    FOREIGN KEY (care_plan_id, care_plan_version) REFERENCES care_plans(care_recipient_id, plan_version)
);

CREATE TABLE visits (
    id                uuid         PRIMARY KEY,
    shift_id          uuid         NOT NULL UNIQUE,
    caregiver_id      uuid         NOT NULL,
    care_plan_version int          NOT NULL,
    status            varchar(20)  NOT NULL CHECK (status IN ('SCHEDULED', 'EN_ROUTE', 'CHECKED_IN', 'CHECKED_OUT', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    en_route_at       timestamptz,
    checkin_at        timestamptz,
    checkin_location  jsonb,
    checkin_method    varchar(20)  CHECK (checkin_method IN ('GPS_FACE', 'CODE', 'GEOFENCE_HOSPITAL')),
    face_match_score  numeric(4,3),
    late_minutes      int,
    checkout_at       timestamptz,
    checkout_location jsonb,
    device_time       timestamptz,
    idempotency_key   varchar(64)  UNIQUE,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0
);

CREATE TABLE task_logs (
    id           uuid PRIMARY KEY,
    visit_id     uuid NOT NULL REFERENCES visits(id),
    care_task_id uuid NOT NULL REFERENCES care_tasks(id),
    result       varchar(10) NOT NULL CHECK (result IN ('DONE', 'SKIPPED', 'PARTIAL')),
    done_at      timestamptz NOT NULL,
    reason       varchar(40),
    note_enc     text,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    version      bigint NOT NULL DEFAULT 0,
    UNIQUE (visit_id, care_task_id)
);

CREATE TABLE vital_signs (
    id              uuid PRIMARY KEY,
    visit_id        uuid NOT NULL REFERENCES visits(id),
    care_recipient_id uuid NOT NULL,
    vital_type      varchar(20) NOT NULL CHECK (vital_type IN ('BP_SYS', 'BP_DIA', 'PULSE', 'TEMP', 'SPO2', 'GLUCOSE', 'RESP_RATE', 'PAIN')),
    value_enc       text NOT NULL,
    unit            varchar(10) NOT NULL,
    measured_at     timestamptz NOT NULL,
    alert_level     varchar(10) NOT NULL CHECK (alert_level IN ('NORMAL', 'WARNING', 'DANGER')),
    created_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL,
    version           bigint       NOT NULL DEFAULT 0
);

CREATE TABLE vital_thresholds (
    care_recipient_id uuid NOT NULL,
    vital_type        varchar(20) NOT NULL CHECK (vital_type IN ('BP_SYS', 'BP_DIA', 'PULSE', 'TEMP', 'SPO2', 'GLUCOSE', 'RESP_RATE', 'PAIN')),
    warn_low          numeric(6,2),
    warn_high         numeric(6,2),
    danger_low        numeric(6,2),
    danger_high       numeric(6,2),
    created_at        timestamptz NOT NULL,
    updated_at        timestamptz NOT NULL,
    version           bigint NOT NULL DEFAULT 0,
    PRIMARY KEY (care_recipient_id, vital_type)
);

CREATE TABLE medication_logs (
    id               uuid PRIMARY KEY,
    visit_id         uuid NOT NULL REFERENCES visits(id),
    prescription_id  uuid,
    medication_name_enc text NOT NULL,
    dose_enc         text NOT NULL,
    route            varchar(20) NOT NULL CHECK (route IN ('ORAL', 'INJECTION', 'INFUSION', 'TOPICAL', 'OTHER')),
    given_at         timestamptz NOT NULL,
    lot_number       varchar(30),
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL,
    version          bigint NOT NULL DEFAULT 0
);

CREATE TABLE care_notes (
    id           uuid PRIMARY KEY,
    visit_id     uuid NOT NULL UNIQUE REFERENCES visits(id),
    content_enc  text NOT NULL,
    is_handover  boolean NOT NULL DEFAULT false,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    version      bigint NOT NULL DEFAULT 0
);

CREATE TABLE visit_photos (
    id          uuid PRIMARY KEY,
    visit_id    uuid NOT NULL REFERENCES visits(id),
    file_key_enc text NOT NULL,
    photo_kind  varchar(20) NOT NULL CHECK (photo_kind IN ('CHECKIN_SELFIE', 'CARE_EVIDENCE', 'ENVIRONMENT', 'OTHER')),
    consent_ref uuid NOT NULL,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    version     bigint NOT NULL DEFAULT 0
);

CREATE TABLE visit_reports (
    id          uuid PRIMARY KEY,
    visit_id    uuid NOT NULL UNIQUE REFERENCES visits(id),
    summary_enc text NOT NULL,
    sent_at     timestamptz,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    version     bigint NOT NULL DEFAULT 0
);

CREATE TABLE location_pings (
    id           uuid PRIMARY KEY,
    shift_id     uuid NOT NULL,
    caregiver_id uuid NOT NULL,
    location     jsonb NOT NULL,
    recorded_at  timestamptz NOT NULL,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    version      bigint NOT NULL DEFAULT 0
);

CREATE INDEX ix_location_pings_shift ON location_pings (shift_id, recorded_at);

CREATE TABLE check_in_codes (
    shift_id    uuid PRIMARY KEY,
    code_hash   varchar(64) NOT NULL,
    expires_at  timestamptz NOT NULL,
    used_at     timestamptz,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    version     bigint NOT NULL DEFAULT 0
);
