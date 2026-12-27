ALTER TABLE shift_offers ADD COLUMN decline_reason varchar(40);
ALTER TABLE shift_offers ADD COLUMN counts_towards_acceptance_rate boolean NOT NULL DEFAULT true;
