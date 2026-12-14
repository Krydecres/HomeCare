-- report-service read models (DD-0138 → DD-0140, DD-0144). US-13-001, US-13-002, US-13-004, US-13-005.
-- report-service only READS facts from events (09_Service_Catalog SV15): never another service's database.

-- Central audit log (US-13-004, US-14-007). Append-only: no UPDATE/DELETE, enforced by trigger below.
CREATE TABLE audit_logs (
    id               uuid         PRIMARY KEY,
    event_id         uuid         NOT NULL UNIQUE,
    occurred_at      timestamptz  NOT NULL,
    actor_account_id uuid,
    actor_ref        varchar(64)  NOT NULL,
    actor_role       varchar(120),
    action           varchar(60)  NOT NULL,
    resource_type    varchar(40)  NOT NULL,
    resource_id      uuid,
    ip_hash          char(64),
    correlation_id   varchar(64),
    producer         varchar(40)  NOT NULL,
    reason           text,
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL,
    version          bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_audit_logs_occurred ON audit_logs (occurred_at DESC);
CREATE INDEX ix_audit_logs_actor ON audit_logs (actor_account_id, occurred_at DESC);
CREATE INDEX ix_audit_logs_resource ON audit_logs (resource_type, resource_id);

CREATE FUNCTION audit_logs_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_logs is append-only (US-13-004)';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tr_audit_logs_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON audit_logs
    FOR EACH STATEMENT EXECUTE FUNCTION audit_logs_append_only();

-- Daily counters per ward and service (dashboard US-13-001). care_service_id NULL = not tied to a service.
CREATE TABLE daily_metrics (
    id              uuid           PRIMARY KEY,
    metric_date     date           NOT NULL,
    ward_code       varchar(10)    NOT NULL,
    care_service_id uuid,
    metric_code     varchar(40)    NOT NULL,
    metric_value    numeric(16, 2) NOT NULL DEFAULT 0,
    created_at      timestamptz    NOT NULL,
    updated_at      timestamptz    NOT NULL,
    version         bigint         NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX ux_daily_metrics_key ON daily_metrics
    (metric_date, ward_code, (COALESCE(care_service_id, '00000000-0000-0000-0000-000000000000'::uuid)), metric_code);

-- Unmet demand per ward × service × time slot (US-13-002).
CREATE TABLE staffing_gaps (
    id               uuid         PRIMARY KEY,
    gap_date         date         NOT NULL,
    ward_code        varchar(10)  NOT NULL,
    care_service_id  uuid,
    time_slot        varchar(10)  NOT NULL CHECK (time_slot IN ('MORNING', 'AFTERNOON', 'EVENING', 'NIGHT')),
    requested_shifts int          NOT NULL DEFAULT 0,
    unfilled_shifts  int          NOT NULL DEFAULT 0,
    waiting_count    int          NOT NULL DEFAULT 0,
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL,
    version          bigint       NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX ux_staffing_gaps_key ON staffing_gaps
    (gap_date, ward_code, (COALESCE(care_service_id, '00000000-0000-0000-0000-000000000000'::uuid)), time_slot);

-- Per-caregiver performance counters (US-13-005). Only ids and counters: no name or personal data.
CREATE TABLE caregiver_performances (
    caregiver_id     uuid         PRIMARY KEY,
    ward_code        varchar(10),
    caregiver_level  varchar(5),
    active           boolean      NOT NULL DEFAULT true,
    completed_shifts int          NOT NULL DEFAULT 0,
    cancelled_shifts int          NOT NULL DEFAULT 0,
    no_show_count    int          NOT NULL DEFAULT 0,
    rating_sum       int          NOT NULL DEFAULT 0,
    rating_count     int          NOT NULL DEFAULT 0,
    incident_count   int          NOT NULL DEFAULT 0,
    last_shift_at    timestamptz,
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL,
    version          bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_caregiver_performances_ward ON caregiver_performances (ward_code, caregiver_level);
