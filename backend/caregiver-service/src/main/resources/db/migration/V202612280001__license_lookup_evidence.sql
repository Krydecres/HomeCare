ALTER TABLE verification_checks ADD COLUMN lookup_source varchar(500);
ALTER TABLE verification_checks ADD COLUMN lookup_evidence_key_enc text;
ALTER TABLE caregivers ADD COLUMN suspected_license_fraud boolean NOT NULL DEFAULT false;
ALTER TABLE caregivers ADD COLUMN license_recheck_due_at timestamptz;
CREATE TABLE license_recheck_runs (
    id uuid PRIMARY KEY,
    quarter_key varchar(7) NOT NULL UNIQUE,
    population_size integer NOT NULL,
    sample_size integer NOT NULL,
    run_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    version bigint NOT NULL DEFAULT 0
);
