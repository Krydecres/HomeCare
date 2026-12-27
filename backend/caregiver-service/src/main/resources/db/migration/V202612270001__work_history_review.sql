ALTER TABLE work_histories ADD COLUMN evidence_type varchar(40);
ALTER TABLE work_histories ADD COLUMN reference_one_relation varchar(120);
ALTER TABLE work_histories ADD COLUMN reference_two_relation varchar(120);
ALTER TABLE work_histories ADD COLUMN reference_review_enc text;
ALTER TABLE work_histories ADD COLUMN reviewed_by uuid;
ALTER TABLE work_histories ADD COLUMN reviewed_at timestamptz;
