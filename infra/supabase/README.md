# Using the shared Supabase project

The team has assigned the existing `CX-Shield` Supabase project to HomeCare too.
Its existing `public` schema contains CX-Shield tables. Keep HomeCare isolated in
the `caregiver` and `dispatch` schemas; do not place HomeCare tables in `public`
or alter its existing permissions/data.

## Connection

1. For the exact host and username format, open **Connect** in the Supabase
   dashboard and select **Session Pooler**, database `postgres`, port `5432`.
   Set `sslmode=require`. The transaction pooler on port `6543` does not support
   the prepared statements used by Hibernate/JPA.
2. Set `DB_URL_CAREGIVER` and `DB_URL_DISPATCH` in the ignored `infra/.env` to
   the JDBC Session Pooler URL. These overrides keep other services and Keycloak
   on local PostgreSQL until their owners configure their own schemas.
3. Set `DB_USERNAME_CAREGIVER`, `DB_USERNAME_DISPATCH` and their matching
   `DB_PASSWORD_*` values in `infra/.env`. Pooler usernames include the project
   reference (for example, `caregiver_svc.<project-ref>`). Do not connect as the
   Supabase `postgres` admin user.
4. Migration `202612140001_homecare_tv4_schemas.sql` creates the isolated
   schemas, least-privilege roles and PostGIS extension. The service roles can
   create objects only in their own schema; each service's Flyway migration
   creates its tables there when it starts.

The local Docker provisioning script at `infra/postgres/init/01-create-schemas.sh`
is for a fresh local HomeCare database. Do not run it against this shared
Supabase project: it changes `public` permissions. Supabase has existing
CX-Shield data and migrations, so preserve them.

The schema migration has been applied to `CX-Shield`; the caregiver and dispatch
tables are created later by Flyway when those services start. The migration
does not change CX-Shield's `public` tables or permissions. Never commit
`infra/.env` or share database passwords in chat.
