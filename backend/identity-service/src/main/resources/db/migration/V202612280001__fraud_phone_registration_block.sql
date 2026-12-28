ALTER TABLE accounts ADD COLUMN fraud_block_phone_hash char(64);
CREATE INDEX idx_accounts_fraud_block_phone_hash ON accounts(fraud_block_phone_hash);
