ALTER TABLE dispatch_requests ADD COLUMN search_tier integer NOT NULL DEFAULT 1;
ALTER TABLE dispatch_requests ADD CONSTRAINT ck_dispatch_search_tier CHECK (search_tier BETWEEN 1 AND 6);
ALTER TABLE shift_offers ADD COLUMN incentive_vnd bigint NOT NULL DEFAULT 0;
ALTER TABLE shift_offers ADD CONSTRAINT ck_shift_offer_incentive CHECK (incentive_vnd >= 0);
