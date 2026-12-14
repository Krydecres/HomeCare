ALTER TABLE caregivers
    ALTER COLUMN rating_avg TYPE double precision USING rating_avg::double precision;
ALTER TABLE verification_checks
    ALTER COLUMN score TYPE double precision USING score::double precision;
ALTER TABLE test_attempts
    ALTER COLUMN score TYPE double precision USING score::double precision;
ALTER TABLE caregiver_training
    ALTER COLUMN score TYPE double precision USING score::double precision;
ALTER TABLE caregiver_tests
    ALTER COLUMN passing_score TYPE double precision USING passing_score::double precision,
    ALTER COLUMN time_limit_minutes TYPE integer USING time_limit_minutes::integer;
ALTER TABLE work_areas
    ALTER COLUMN max_radius_km TYPE integer USING max_radius_km::integer;
ALTER TABLE weekly_availabilities
    ALTER COLUMN day_of_week TYPE integer USING day_of_week::integer;
