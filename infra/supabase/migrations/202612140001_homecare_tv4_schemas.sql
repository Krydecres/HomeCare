-- Isolate the TV4 HomeCare services in the shared CX-Shield Supabase project.
-- This migration intentionally leaves CX-Shield's public schema and privileges unchanged.
CREATE EXTENSION IF NOT EXISTS postgis WITH SCHEMA extensions;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'caregiver_svc') THEN
    CREATE ROLE caregiver_svc NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'dispatch_svc') THEN
    CREATE ROLE dispatch_svc NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
  END IF;
END
$$;

CREATE SCHEMA IF NOT EXISTS caregiver;
CREATE SCHEMA IF NOT EXISTS dispatch;
REVOKE ALL ON SCHEMA caregiver FROM PUBLIC;
REVOKE ALL ON SCHEMA dispatch FROM PUBLIC;
GRANT USAGE, CREATE ON SCHEMA caregiver TO caregiver_svc;
GRANT USAGE, CREATE ON SCHEMA dispatch TO dispatch_svc;
ALTER ROLE caregiver_svc SET search_path = caregiver, extensions;
ALTER ROLE dispatch_svc SET search_path = dispatch, extensions;
