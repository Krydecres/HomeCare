-- customer-service domain tables (DD-0025 → DD-0042, DD-0141 → DD-0143; EP02, US-14-005).
-- Sensitive health & PII columns (*_enc) are encrypted at rest via EncryptedStringConverter (AES-256-GCM, R-17).

CREATE TABLE customers (
    id                 uuid         PRIMARY KEY,
    account_id         uuid         NOT NULL UNIQUE,
    full_name          varchar(100) NOT NULL,
    date_of_birth      date,
    phone_enc          text,
    preferred_language varchar(50)  NOT NULL DEFAULT 'Tiếng Việt',
    deleted_at         timestamptz,
    created_at         timestamptz  NOT NULL,
    updated_at         timestamptz  NOT NULL,
    version            bigint       NOT NULL DEFAULT 0
);

CREATE TABLE care_recipients (
    id                         uuid          PRIMARY KEY,
    owner_customer_id          uuid          NOT NULL REFERENCES customers (id),
    full_name                  varchar(100)  NOT NULL,
    date_of_birth              date          NOT NULL,
    gender                     varchar(10)   NOT NULL CHECK (gender IN ('MALE', 'FEMALE', 'OTHER')),
    relationship               varchar(30)   NOT NULL,
    recipient_type             varchar(20)   NOT NULL CHECK (recipient_type IN (
                                   'ELDERLY', 'PATIENT', 'NEWBORN', 'POSTPARTUM_MOTHER')),
    mobility_level             varchar(20)   NOT NULL CHECK (mobility_level IN (
                                   'SELF_SUFFICIENT', 'ASSISTED', 'BEDRIDDEN')),
    cognitive_status           varchar(20)   NOT NULL CHECK (cognitive_status IN (
                                   'ALERT', 'IMPAIRED', 'DEMENTIA')),
    dependency_level           varchar(20)   NOT NULL DEFAULT 'PARTIAL' CHECK (dependency_level IN (
                                   'INDEPENDENT', 'PARTIAL', 'FULL')),
    lives_alone                boolean       NOT NULL DEFAULT false,
    weight_kg                  numeric(5, 2) CHECK (weight_kg IS NULL OR weight_kg > 0),
    height_cm                  smallint      CHECK (height_cm IS NULL OR height_cm > 0),
    preferred_language         varchar(50),
    hobbies                    text,
    avatar_key                 text,
    elder_account_id           uuid,
    mother_recipient_id        uuid          REFERENCES care_recipients (id),
    newborn_details            jsonb,
    matching_preferences       jsonb,
    blood_type                 varchar(10),
    preferred_hospital_name    varchar(150),
    preferred_hospital_address varchar(255),
    bhyt_number_enc            text,
    deleted_at                 timestamptz,
    created_at                 timestamptz   NOT NULL,
    updated_at                 timestamptz   NOT NULL,
    version                    bigint        NOT NULL DEFAULT 0
);
CREATE INDEX ix_care_recipients_owner ON care_recipients (owner_customer_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_care_recipients_elder_account ON care_recipients (elder_account_id) WHERE elder_account_id IS NOT NULL;

CREATE TABLE health_profiles (
    id                          uuid        PRIMARY KEY,
    care_recipient_id           uuid        NOT NULL UNIQUE REFERENCES care_recipients (id),
    conditions_enc              text,
    allergies_enc               text,
    medications_enc             text,
    mobility_notes_enc          text,
    medical_devices             jsonb       NOT NULL DEFAULT '[]'::jsonb,
    risk_flags                  jsonb       NOT NULL DEFAULT '[]'::jsonb,
    infectious_ppe_required     boolean     NOT NULL DEFAULT false,
    infectious_disclose_name    boolean     NOT NULL DEFAULT false,
    infectious_detail_enc       text,
    family_wishes_enc           text,
    discharge_document_keys_enc text,
    updated_by_account_id       uuid,
    profile_version             integer     NOT NULL DEFAULT 1,
    created_at                  timestamptz NOT NULL,
    updated_at                  timestamptz NOT NULL,
    version                     bigint      NOT NULL DEFAULT 0
);

CREATE TABLE care_addresses (
    id                         uuid             PRIMARY KEY,
    care_recipient_id          uuid             NOT NULL REFERENCES care_recipients (id),
    location_type              varchar(20)      NOT NULL CHECK (location_type IN ('HOME', 'HOSPITAL')),
    province_code              varchar(10),
    province_name              varchar(100),
    ward_code                  varchar(10)      NOT NULL,
    ward_name                  varchar(100),
    address_line_enc           text,
    latitude                   double precision,
    longitude                  double precision,
    entrance_notes             text,
    has_pets                   boolean          NOT NULL DEFAULT false,
    has_indoor_camera          boolean          NOT NULL DEFAULT false,
    has_cohabitants            boolean          NOT NULL DEFAULT true,
    hospital_id                uuid,
    hospital_name              varchar(150),
    department                 varchar(100),
    floor                      varchar(20),
    room                       varchar(20),
    bed                        varchar(20),
    access_notes               text,
    requires_ward_registration boolean          NOT NULL DEFAULT false,
    service_area_active        boolean          NOT NULL DEFAULT true,
    is_default                 boolean          NOT NULL DEFAULT false,
    created_at                 timestamptz      NOT NULL,
    updated_at                 timestamptz      NOT NULL,
    version                    bigint           NOT NULL DEFAULT 0,
    CONSTRAINT ck_care_addresses_hospital CHECK (location_type <> 'HOSPITAL' OR hospital_id IS NOT NULL)
);
CREATE INDEX ix_care_addresses_recipient ON care_addresses (care_recipient_id);

CREATE TABLE emergency_contacts (
    id                uuid         PRIMARY KEY,
    care_recipient_id uuid         NOT NULL REFERENCES care_recipients (id),
    full_name         varchar(100) NOT NULL,
    relationship      varchar(30)  NOT NULL,
    phone_enc         text         NOT NULL,
    province_code     varchar(10),
    priority          smallint     NOT NULL CHECK (priority >= 1),
    has_house_key     boolean      NOT NULL DEFAULT false,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_emergency_contacts_recipient ON emergency_contacts (care_recipient_id, priority);

CREATE TABLE guardianships (
    id                 uuid        PRIMARY KEY,
    care_recipient_id  uuid        NOT NULL REFERENCES care_recipients (id),
    customer_id        uuid        REFERENCES customers (id),
    invited_phone_enc  text,
    invited_phone_hash char(64),
    guardian_role      varchar(20) NOT NULL CHECK (guardian_role IN ('OWNER', 'MANAGER', 'VIEWER')),
    invite_token_hash  char(64)    UNIQUE,
    invited_at         timestamptz NOT NULL,
    expires_at         timestamptz,
    accepted_at        timestamptz,
    revoked_at         timestamptz,
    notify_shifts      boolean     NOT NULL DEFAULT true,
    created_at         timestamptz NOT NULL,
    updated_at         timestamptz NOT NULL,
    version            bigint      NOT NULL DEFAULT 0
);
CREATE INDEX ix_guardianships_recipient ON guardianships (care_recipient_id) WHERE revoked_at IS NULL;
CREATE INDEX ix_guardianships_customer ON guardianships (customer_id) WHERE revoked_at IS NULL;

CREATE TABLE recipient_consents (
    id                    uuid        PRIMARY KEY,
    care_recipient_id     uuid        NOT NULL REFERENCES care_recipients (id),
    consent_type          varchar(30) NOT NULL CHECK (consent_type IN ('CARE', 'PHOTO', 'DATA_SHARING')),
    granted               boolean     NOT NULL DEFAULT true,
    method                varchar(30) NOT NULL,
    guardian_attestation  boolean     NOT NULL DEFAULT false,
    guardian_relationship varchar(30),
    policy_version        varchar(20) NOT NULL DEFAULT '2026.11',
    given_by              uuid        NOT NULL,
    document_key_enc      text,
    given_at              timestamptz NOT NULL,
    created_at            timestamptz NOT NULL,
    updated_at            timestamptz NOT NULL,
    version               bigint      NOT NULL DEFAULT 0
);
CREATE INDEX ix_recipient_consents_recipient ON recipient_consents (care_recipient_id, consent_type);

CREATE TABLE caregiver_preferences (
    id                uuid         PRIMARY KEY,
    customer_id       uuid         NOT NULL REFERENCES customers (id),
    care_recipient_id uuid,
    caregiver_id      uuid         NOT NULL,
    preference        varchar(10)  NOT NULL CHECK (preference IN ('FAVORITE', 'BLOCKED')),
    reason            varchar(255),
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0,
    CONSTRAINT ux_caregiver_preferences UNIQUE (customer_id, caregiver_id)
);

CREATE TABLE shift_access_grants (
    id                   uuid        PRIMARY KEY,
    shift_id             uuid        NOT NULL UNIQUE,
    care_recipient_id    uuid        NOT NULL REFERENCES care_recipients (id),
    caregiver_account_id uuid        NOT NULL,
    caregiver_name       varchar(100),
    caregiver_avatar_key text,
    start_time           timestamptz NOT NULL,
    end_time             timestamptz NOT NULL,
    revoked              boolean     NOT NULL DEFAULT false,
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL,
    version              bigint      NOT NULL DEFAULT 0
);
CREATE INDEX ix_shift_access_grants_lookup
    ON shift_access_grants (care_recipient_id, caregiver_account_id) WHERE revoked = false;
