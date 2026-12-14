-- Let the two isolated HomeCare services use PostGIS types/functions without
-- granting CREATE or ownership on the shared extensions schema.
GRANT USAGE ON SCHEMA extensions TO caregiver_svc, dispatch_svc;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA extensions TO caregiver_svc, dispatch_svc;
