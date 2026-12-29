ALTER TABLE caregivers ADD COLUMN cancellation_blocked_until timestamptz;

CREATE TABLE caregiver_cancellations (
    id uuid PRIMARY KEY,
    shift_id uuid NOT NULL UNIQUE,
    caregiver_id uuid NOT NULL REFERENCES caregivers(id),
    cancelled_at timestamptz NOT NULL,
    late boolean NOT NULL,
    reason_enc text NOT NULL,
    evidence_key_enc text,
    waived_at timestamptz,
    waived_by uuid,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    version bigint NOT NULL DEFAULT 0
);
CREATE INDEX idx_caregiver_cancellations_window ON caregiver_cancellations(caregiver_id, cancelled_at);
