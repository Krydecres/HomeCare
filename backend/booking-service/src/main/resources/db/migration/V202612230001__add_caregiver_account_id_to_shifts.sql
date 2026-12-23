-- Store caregiver account_id alongside caregiver profile id on shifts so access control and wallets use account_id
-- while partner affiliation lookup (payment-service -> caregiver-service) and caregiver events use caregiver_id.
ALTER TABLE shifts
    ADD COLUMN caregiver_account_id uuid,
    ADD COLUMN backup_caregiver_account_id uuid;

CREATE INDEX ix_shifts_caregiver_account
    ON shifts (caregiver_account_id, start_at)
    WHERE caregiver_account_id IS NOT NULL;
