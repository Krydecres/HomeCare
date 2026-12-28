ALTER TABLE shifts ADD COLUMN incentive_vnd bigint NOT NULL DEFAULT 0;
ALTER TABLE shifts ADD CONSTRAINT ck_shift_incentive_vnd CHECK (incentive_vnd >= 0);
