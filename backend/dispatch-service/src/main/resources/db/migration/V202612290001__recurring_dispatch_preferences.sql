ALTER TABLE dispatch_preferences ADD COLUMN customer_account_id uuid;
ALTER TABLE dispatch_preferences ADD COLUMN accept_backup_caregiver boolean NOT NULL DEFAULT false;
ALTER TABLE dispatch_preferences ADD COLUMN backup_account_id uuid;
