ALTER TABLE dispatch_requests
    ADD COLUMN replacement_requested boolean NOT NULL DEFAULT false;

ALTER TABLE dispatch_requests
    ADD COLUMN replacement_caregiver_id uuid;

ALTER TABLE dispatch_requests
    ADD COLUMN ward_code varchar(10);
