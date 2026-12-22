-- incident-service: business tables (US-09-001→012, DD-0133→0137).
-- Schema incident is created by infra/postgres/init (owner incident_svc); Flyway runs with default-schema=incident.

CREATE TABLE incidents (
    id                uuid         PRIMARY KEY,
    incident_code     varchar(12)  NOT NULL UNIQUE,
    incident_type     varchar(30)  NOT NULL CHECK (incident_type IN ('SOS', 'MEDICAL', 'SAFETY', 'PROPERTY', 'NO_ACCESS', 'MISSING_PERSON', 'DEATH', 'CAREGIVER_ILLNESS', 'INFECTIOUS_DISEASE')),
    priority          varchar(2)   NOT NULL CHECK (priority IN ('P1', 'P2', 'P3', 'P4')),
    status            varchar(15)  NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED')),
    shift_id          uuid,
    care_recipient_id uuid,
    reporter_account_id uuid NOT NULL,
    location          jsonb,
    silent            boolean      NOT NULL DEFAULT false,
    at_hospital       boolean      NOT NULL DEFAULT false,
    closed_at         timestamptz,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0
);

CREATE TABLE incident_actions (
    id           uuid PRIMARY KEY,
    incident_id  uuid NOT NULL REFERENCES incidents(id),
    actor_account_id uuid NOT NULL,
    action_type  varchar(30) NOT NULL,
    note_enc     text,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    version      bigint NOT NULL DEFAULT 0
);

CREATE TABLE incident_reports (
    id          uuid PRIMARY KEY,
    incident_id uuid NOT NULL UNIQUE REFERENCES incidents(id),
    content_enc text NOT NULL,
    locked_at   timestamptz,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    version     bigint NOT NULL DEFAULT 0
);

CREATE TABLE welfare_checks (
    id              uuid PRIMARY KEY,
    care_recipient_id uuid NOT NULL,
    reason          text NOT NULL,
    status          varchar(15) NOT NULL CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    assignee_id     uuid,
    result_note     text,
    created_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL,
    version         bigint NOT NULL DEFAULT 0
);
