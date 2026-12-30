ALTER TABLE earning_lines ADD COLUMN incentive_vnd bigint NOT NULL DEFAULT 0;
ALTER TABLE earning_lines ADD CONSTRAINT ck_earning_incentive_vnd CHECK (incentive_vnd >= 0);
