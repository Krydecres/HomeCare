-- care-record-service: add care_recipient_id and scheduled_start to visits (NM-0435, US-14-001).
ALTER TABLE care_record.visits
    ADD COLUMN IF NOT EXISTS care_recipient_id UUID;

ALTER TABLE care_record.visits
    ADD COLUMN IF NOT EXISTS scheduled_start TIMESTAMPTZ;
