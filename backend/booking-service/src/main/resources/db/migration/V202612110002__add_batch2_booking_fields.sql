-- Batch 2 columns for booking-service (US-05-003, US-05-004, US-05-006, US-05-015, US-07-007).

ALTER TABLE bookings
    ADD COLUMN night_rest_available boolean NOT NULL DEFAULT false;

ALTER TABLE waitlist_entries
    ADD COLUMN preferred_ward_code     varchar(10),
    ADD COLUMN relax_gender_preference boolean NOT NULL DEFAULT false,
    ADD COLUMN accept_new_caregiver    boolean NOT NULL DEFAULT false,
    ADD COLUMN offer_expires_at        timestamptz,
    ADD COLUMN notes                   text;

ALTER TABLE prescriptions
    ADD COLUMN content_type              varchar(100),
    ADD COLUMN facility_name_enc         text,
    ADD COLUMN issued_date               date,
    ADD COLUMN summary_enc               text,
    ADD COLUMN verified_by_caregiver_at  timestamptz,
    ADD COLUMN verified_by               uuid;
