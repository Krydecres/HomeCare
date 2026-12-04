-- catalog-service domain tables (DD-0067 → DD-0076, US-04-001 → 008, US-13-006, US-13-008).

CREATE TABLE skill_definitions (
    skill_code       varchar(40)  PRIMARY KEY,
    name             varchar(100) NOT NULL,
    requires_medical boolean      NOT NULL DEFAULT false,
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL,
    version          bigint       NOT NULL DEFAULT 0
);

CREATE TABLE care_services (
    id                    uuid         PRIMARY KEY,
    code                  varchar(30)  NOT NULL UNIQUE,
    name                  varchar(150) NOT NULL,
    category              varchar(30)  NOT NULL CHECK (category IN (
                              'ELDERLY', 'PATIENT', 'MOTHER_BABY', 'HOSPITAL_SITTING', 'REHABILITATION', 'PALLIATIVE')),
    requires_medical      boolean      NOT NULL DEFAULT false,
    staff_type            varchar(20)  NOT NULL DEFAULT 'CARE_WORKER' CHECK (staff_type IN ('CARE_WORKER', 'NURSE')),
    min_level             varchar(5)   NOT NULL DEFAULT 'C1',
    required_skills       jsonb        NOT NULL DEFAULT '[]'::jsonb,
    included_tasks        jsonb        NOT NULL DEFAULT '[]'::jsonb,
    excluded_tasks        jsonb        NOT NULL DEFAULT '[]'::jsonb,
    supplies_prepared_by  varchar(30)  NOT NULL DEFAULT 'CUSTOMER',
    min_duration_hours    integer      NOT NULL DEFAULT 4 CHECK (min_duration_hours >= 1 AND min_duration_hours <= 24),
    required_staff_count  integer      NOT NULL DEFAULT 1 CHECK (required_staff_count IN (1, 2)),
    requires_prescription boolean      NOT NULL DEFAULT false,
    allowed_ward_codes    jsonb        NOT NULL DEFAULT '[]'::jsonb,
    description           text,
    visible               boolean      NOT NULL DEFAULT true,
    created_at            timestamptz  NOT NULL,
    updated_at            timestamptz  NOT NULL,
    version               bigint       NOT NULL DEFAULT 0
);

CREATE TABLE service_prices (
    id              uuid        PRIMARY KEY,
    care_service_id uuid        NOT NULL REFERENCES care_services (id),
    price_unit      varchar(12) NOT NULL CHECK (price_unit IN ('HOUR', 'SHIFT_12H', 'SHIFT_24H', 'DAY')),
    caregiver_level varchar(5)  NOT NULL DEFAULT 'C1',
    ward_code       varchar(10),
    price_vnd       bigint      NOT NULL CHECK (price_vnd > 0),
    effective_from  date        NOT NULL,
    effective_to    date,
    created_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL,
    version         bigint      NOT NULL DEFAULT 0,
    CONSTRAINT ck_service_prices_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);
CREATE INDEX ix_service_prices_service ON service_prices (care_service_id, price_unit, effective_from);

CREATE TABLE surcharges (
    id              uuid        PRIMARY KEY,
    surcharge_type  varchar(20) NOT NULL UNIQUE CHECK (surcharge_type IN (
                        'NIGHT', 'WEEKEND', 'HOLIDAY', 'URGENT', 'TWO_STAFF')),
    rate_bps        integer     NOT NULL DEFAULT 0 CHECK (rate_bps >= 0 AND rate_bps <= 10000),
    flat_amount_vnd bigint      NOT NULL DEFAULT 0 CHECK (flat_amount_vnd >= 0),
    rule            jsonb       NOT NULL DEFAULT '{}'::jsonb,
    active          boolean     NOT NULL DEFAULT true,
    created_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL,
    version         bigint      NOT NULL DEFAULT 0
);

CREATE TABLE service_packages (
    id                 uuid         PRIMARY KEY,
    code               varchar(30)  NOT NULL UNIQUE,
    name               varchar(150) NOT NULL,
    care_service_id    uuid         NOT NULL REFERENCES care_services (id),
    session_count      integer      NOT NULL CHECK (session_count >= 2),
    hours_per_session  integer      NOT NULL DEFAULT 4 CHECK (hours_per_session >= 1),
    validity_days      integer      NOT NULL DEFAULT 30 CHECK (validity_days >= 1),
    discount_bps       integer      NOT NULL CHECK (discount_bps >= 0 AND discount_bps <= 5000),
    payment_cycle      varchar(20)  NOT NULL DEFAULT 'PREPAID' CHECK (payment_cycle IN ('PREPAID', 'WEEKLY')),
    refund_policy_note text,
    visible            boolean      NOT NULL DEFAULT true,
    created_at         timestamptz  NOT NULL,
    updated_at         timestamptz  NOT NULL,
    version            bigint       NOT NULL DEFAULT 0
);

CREATE TABLE service_areas (
    id                   uuid             PRIMARY KEY,
    ward_code            varchar(10)      NOT NULL UNIQUE,
    province_code        varchar(10)      NOT NULL,
    province_name        varchar(100)     NOT NULL,
    name                 varchar(100)     NOT NULL,
    status               varchar(20)      NOT NULL CHECK (status IN ('ACTIVE', 'COMING_SOON', 'SUSPENDED')),
    center_lat           double precision,
    center_lng           double precision,
    radius_meters        integer          NOT NULL DEFAULT 5000,
    boundary_geojson     text,
    suspension_reason    text,
    suspended_until      timestamptz,
    emergency_suspension boolean          NOT NULL DEFAULT false,
    created_at           timestamptz      NOT NULL,
    updated_at           timestamptz      NOT NULL,
    version              bigint           NOT NULL DEFAULT 0
);

CREATE TABLE service_area_waitlists (
    id                uuid         PRIMARY KEY,
    ward_code         varchar(10)  NOT NULL,
    account_id        uuid         NOT NULL,
    care_service_code varchar(30),
    note              varchar(255),
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0,
    CONSTRAINT ux_service_area_waitlists UNIQUE (ward_code, account_id)
);

CREATE TABLE hospitals (
    id                uuid             PRIMARY KEY,
    code              varchar(30)      NOT NULL UNIQUE,
    name              varchar(150)     NOT NULL,
    ward_code         varchar(10)      NOT NULL,
    address           varchar(255)     NOT NULL,
    latitude          double precision NOT NULL,
    longitude         double precision NOT NULL,
    geofence_radius_m integer          NOT NULL DEFAULT 250 CHECK (geofence_radius_m >= 50 AND geofence_radius_m <= 2000),
    geofence_geojson  text,
    visiting_hours    varchar(100),
    notes             text,
    visible           boolean          NOT NULL DEFAULT true,
    created_at        timestamptz      NOT NULL,
    updated_at        timestamptz      NOT NULL,
    version           bigint           NOT NULL DEFAULT 0
);

CREATE TABLE policy_versions (
    id                         uuid        PRIMARY KEY,
    policy_version             integer     NOT NULL UNIQUE,
    cancel_rules               jsonb       NOT NULL,
    commission_bps_by_level    jsonb       NOT NULL,
    default_hospital_share_bps integer     NOT NULL DEFAULT 500 CHECK (default_hospital_share_bps >= 0),
    platform_fee_vnd           bigint      NOT NULL DEFAULT 10000 CHECK (platform_fee_vnd >= 0),
    no_show_fee_vnd            bigint      NOT NULL CHECK (no_show_fee_vnd >= 0),
    payout_hold_hours          integer     NOT NULL DEFAULT 24 CHECK (payout_hold_hours >= 0),
    operational_params         jsonb       NOT NULL DEFAULT '{}'::jsonb,
    effective_from             timestamptz NOT NULL,
    status                     varchar(10) NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE', 'EXPIRED')),
    created_by                 varchar(64),
    change_note                text,
    created_at                 timestamptz NOT NULL,
    updated_at                 timestamptz NOT NULL,
    version                    bigint      NOT NULL DEFAULT 0
);

CREATE TABLE promotions (
    id                   uuid         PRIMARY KEY,
    code                 varchar(30)  NOT NULL UNIQUE,
    name                 varchar(150) NOT NULL,
    discount_type        varchar(10)  NOT NULL CHECK (discount_type IN ('PERCENT', 'AMOUNT')),
    discount_value       bigint       NOT NULL CHECK (discount_value > 0),
    max_discount_vnd     bigint,
    min_order_vnd        bigint       NOT NULL DEFAULT 0 CHECK (min_order_vnd >= 0),
    max_uses             integer      NOT NULL DEFAULT 100 CHECK (max_uses >= 1),
    used_count           integer      NOT NULL DEFAULT 0 CHECK (used_count >= 0),
    one_per_account      boolean      NOT NULL DEFAULT true,
    compensation_voucher boolean      NOT NULL DEFAULT false,
    target_account_id    uuid,
    valid_from           timestamptz  NOT NULL,
    valid_to             timestamptz  NOT NULL,
    active               boolean      NOT NULL DEFAULT true,
    created_at           timestamptz  NOT NULL,
    updated_at           timestamptz  NOT NULL,
    version              bigint       NOT NULL DEFAULT 0,
    CONSTRAINT ck_promotions_dates CHECK (valid_to > valid_from)
);

CREATE TABLE promotion_usages (
    id           uuid        PRIMARY KEY,
    promotion_id uuid        NOT NULL REFERENCES promotions (id),
    account_id   uuid        NOT NULL,
    used_at      timestamptz NOT NULL,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    version      bigint      NOT NULL DEFAULT 0,
    CONSTRAINT ux_promotion_usages UNIQUE (promotion_id, account_id)
);
