ALTER TABLE dispatch_requests
    ALTER COLUMN radius_km TYPE integer USING radius_km::integer;
ALTER TABLE caregiver_snapshots
    ALTER COLUMN radius_km TYPE integer USING radius_km::integer,
    ALTER COLUMN rating_avg TYPE double precision USING rating_avg::double precision;
ALTER TABLE shift_offers
    ALTER COLUMN score TYPE double precision USING score::double precision;
