-- payment-service tables (DD-0109 → DD-0122). EP10 (US-10-001 → US-10-015).
-- Sensitive keys/numbers (account_number_enc, holder_name_enc, transfer_file_key_enc, file_key_enc) use AES-256-GCM.

CREATE SEQUENCE invoice_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE payout_batch_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE payments (
    id                  uuid         PRIMARY KEY,
    booking_id          uuid         NOT NULL,
    customer_id         uuid         NOT NULL,
    gateway             varchar(10)  NOT NULL CHECK (gateway IN ('VNPAY', 'MOMO')),
    gateway_txn_ref     varchar(64)  NOT NULL UNIQUE,
    amount_vnd          bigint       NOT NULL CHECK (amount_vnd > 0),
    refunded_vnd        bigint       NOT NULL DEFAULT 0 CHECK (refunded_vnd >= 0 AND refunded_vnd <= amount_vnd),
    status              varchar(20)  NOT NULL CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED', 'REFUNDED', 'PARTIALLY_REFUNDED')),
    payment_purpose     varchar(20)  NOT NULL CHECK (payment_purpose IN ('BOOKING', 'ADDITIONAL', 'TIP')),
    target_caregiver_id uuid,
    shift_id            uuid,
    gateway_order_url   text,
    raw_callback        jsonb,
    paid_at             timestamptz,
    created_at          timestamptz  NOT NULL,
    updated_at          timestamptz  NOT NULL,
    version             bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_payments_booking ON payments (booking_id, created_at DESC);
CREATE INDEX ix_payments_customer ON payments (customer_id, created_at DESC);

CREATE TABLE ledger_entries (
    id           uuid         PRIMARY KEY,
    journal_id   uuid         NOT NULL,
    account_code varchar(40)  NOT NULL,
    debit_vnd    bigint       NOT NULL CHECK (debit_vnd >= 0),
    credit_vnd   bigint       NOT NULL CHECK (credit_vnd >= 0),
    ref_type     varchar(30)  NOT NULL,
    ref_id       uuid         NOT NULL,
    description  text,
    created_at   timestamptz  NOT NULL,
    updated_at   timestamptz  NOT NULL,
    version      bigint       NOT NULL DEFAULT 0,
    CONSTRAINT ck_ledger_one_side CHECK (debit_vnd > 0 OR credit_vnd > 0)
);
CREATE INDEX ix_ledger_journal ON ledger_entries (journal_id);
CREATE INDEX ix_ledger_ref ON ledger_entries (ref_type, ref_id);

CREATE TABLE wallets (
    id                  uuid         PRIMARY KEY,
    owner_type          varchar(15)  NOT NULL CHECK (owner_type IN ('CAREGIVER', 'PARTNER_ORG')),
    owner_id            uuid         NOT NULL,
    pending_vnd         bigint       NOT NULL DEFAULT 0 CHECK (pending_vnd >= 0),
    available_vnd       bigint       NOT NULL DEFAULT 0 CHECK (available_vnd >= 0),
    payout_locked_until timestamptz,
    created_at          timestamptz  NOT NULL,
    updated_at          timestamptz  NOT NULL,
    version             bigint       NOT NULL DEFAULT 0,
    CONSTRAINT uq_wallets_owner UNIQUE (owner_type, owner_id)
);

CREATE TABLE earning_lines (
    id                uuid         PRIMARY KEY,
    wallet_id         uuid         NOT NULL REFERENCES wallets (id),
    booking_id        uuid         NOT NULL,
    shift_id          uuid         NOT NULL,
    shift_code        varchar(12)  NOT NULL,
    caregiver_id      uuid         NOT NULL,
    partner_org_id    uuid,
    partner_org_name  varchar(150),
    gross_vnd         bigint       NOT NULL CHECK (gross_vnd >= 0),
    commission_vnd    bigint       NOT NULL CHECK (commission_vnd >= 0),
    partner_share_vnd bigint       NOT NULL DEFAULT 0 CHECK (partner_share_vnd >= 0),
    tax_vnd           bigint       NOT NULL DEFAULT 0 CHECK (tax_vnd >= 0),
    net_vnd           bigint       NOT NULL CHECK (net_vnd >= 0),
    status            varchar(20)  NOT NULL CHECK (status IN ('PENDING', 'AVAILABLE', 'DISPUTED', 'PAID_OUT')),
    available_at      timestamptz  NOT NULL,
    completed_at      timestamptz  NOT NULL,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    version           bigint       NOT NULL DEFAULT 0,
    CONSTRAINT uq_earning_shift_wallet UNIQUE (shift_id, wallet_id)
);
CREATE INDEX ix_earnings_wallet ON earning_lines (wallet_id, completed_at DESC);
CREATE INDEX ix_earnings_release ON earning_lines (status, available_at) WHERE status = 'PENDING';
CREATE INDEX ix_earnings_partner ON earning_lines (partner_org_id, completed_at DESC) WHERE partner_org_id IS NOT NULL;

CREATE TABLE bank_accounts (
    id                 uuid         PRIMARY KEY,
    owner_type         varchar(15)  NOT NULL CHECK (owner_type IN ('CAREGIVER', 'PARTNER_ORG')),
    owner_id           uuid         NOT NULL,
    bank_code          varchar(10)  NOT NULL,
    account_number_enc text         NOT NULL,
    account_last4      varchar(4)   NOT NULL,
    holder_name_enc    text         NOT NULL,
    verified           boolean      NOT NULL DEFAULT false,
    created_at         timestamptz  NOT NULL,
    updated_at         timestamptz  NOT NULL,
    version            bigint       NOT NULL DEFAULT 0,
    CONSTRAINT uq_bank_accounts_owner UNIQUE (owner_type, owner_id)
);

CREATE TABLE payout_batches (
    id                    uuid         PRIMARY KEY,
    batch_code            varchar(20)  NOT NULL UNIQUE,
    total_amount_vnd      bigint       NOT NULL CHECK (total_amount_vnd >= 0),
    payout_count          int          NOT NULL CHECK (payout_count > 0),
    created_by            uuid         NOT NULL,
    approved_by           uuid,
    second_approved_by    uuid,
    status                varchar(30)  NOT NULL CHECK (status IN ('CREATED', 'PENDING_SECOND_APPROVAL', 'APPROVED', 'PAID', 'REJECTED')),
    transfer_file_key_enc text,
    external_batch_ref    varchar(64),
    paid_at               timestamptz,
    created_at            timestamptz  NOT NULL,
    updated_at            timestamptz  NOT NULL,
    version               bigint       NOT NULL DEFAULT 0
);

CREATE TABLE payouts (
    id               uuid         PRIMARY KEY,
    wallet_id        uuid         NOT NULL REFERENCES wallets (id),
    amount_vnd       bigint       NOT NULL CHECK (amount_vnd > 0),
    status           varchar(20)  NOT NULL CHECK (status IN ('REQUESTED', 'IN_BATCH', 'APPROVED', 'PAID', 'REJECTED')),
    batch_id         uuid         REFERENCES payout_batches (id),
    requested_at     timestamptz  NOT NULL,
    rejection_reason text,
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL,
    version          bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_payouts_wallet ON payouts (wallet_id, requested_at DESC);
CREATE INDEX ix_payouts_status ON payouts (status, requested_at);

CREATE TABLE refunds (
    id                 uuid         PRIMARY KEY,
    payment_id         uuid         NOT NULL REFERENCES payments (id),
    booking_id         uuid         NOT NULL,
    amount_vnd         bigint       NOT NULL CHECK (amount_vnd > 0),
    reason             text         NOT NULL,
    refund_type        varchar(10)  NOT NULL CHECK (refund_type IN ('AUTO', 'MANUAL')),
    status             varchar(30)  NOT NULL CHECK (status IN ('PENDING', 'PENDING_SECOND_APPROVAL', 'APPROVED', 'SUCCEEDED', 'FAILED', 'REJECTED')),
    gateway_refund_ref varchar(64),
    created_by         uuid,
    approved_by        uuid,
    second_approved_by uuid,
    processed_at       timestamptz,
    created_at         timestamptz  NOT NULL,
    updated_at         timestamptz  NOT NULL,
    version            bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_refunds_payment ON refunds (payment_id, created_at DESC);
CREATE INDEX ix_refunds_booking ON refunds (booking_id);

CREATE TABLE invoices (
    id             uuid         PRIMARY KEY,
    payment_id     uuid         NOT NULL REFERENCES payments (id),
    customer_id    uuid         NOT NULL,
    invoice_number varchar(30)  NOT NULL UNIQUE,
    file_key_enc   text         NOT NULL,
    e_invoice_ref  varchar(64),
    company_name   varchar(200),
    tax_code       varchar(30),
    company_address text,
    email          varchar(150),
    total_vnd      bigint       NOT NULL CHECK (total_vnd >= 0),
    issued_at      timestamptz  NOT NULL,
    created_at     timestamptz  NOT NULL,
    updated_at     timestamptz  NOT NULL,
    version        bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_invoices_customer ON invoices (customer_id, issued_at DESC);

CREATE TABLE reconciliation_exceptions (
    id              uuid         PRIMARY KEY,
    run_date        date         NOT NULL,
    source          varchar(15)  NOT NULL CHECK (source IN ('VNPAY', 'MOMO', 'PARTNER_REPORT')),
    exception_type  varchar(40)  NOT NULL,
    external_ref    varchar(64)  NOT NULL,
    diff_vnd        bigint       NOT NULL,
    status          varchar(15)  NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED')),
    assignee_id     uuid,
    resolution_note text,
    resolved_at     timestamptz,
    created_at      timestamptz  NOT NULL,
    updated_at      timestamptz  NOT NULL,
    version         bigint       NOT NULL DEFAULT 0
);
CREATE INDEX ix_recon_exceptions_status ON reconciliation_exceptions (status, run_date DESC);

CREATE TABLE partner_settlements (
    id             uuid         PRIMARY KEY,
    partner_org_id uuid         NOT NULL,
    period         char(7)      NOT NULL,
    total_shifts   int          NOT NULL CHECK (total_shifts >= 0),
    share_vnd      bigint       NOT NULL CHECK (share_vnd >= 0),
    status         varchar(15)  NOT NULL CHECK (status IN ('OPEN', 'CONFIRMED', 'DISPUTED', 'PAID')),
    confirmed_by   uuid,
    confirmed_at   timestamptz,
    created_at     timestamptz  NOT NULL,
    updated_at     timestamptz  NOT NULL,
    version        bigint       NOT NULL DEFAULT 0,
    CONSTRAINT uq_partner_settlement_period UNIQUE (partner_org_id, period)
);

CREATE TABLE tax_withholdings (
    id           uuid         PRIMARY KEY,
    caregiver_id uuid         NOT NULL,
    period       char(7)      NOT NULL,
    taxable_vnd  bigint       NOT NULL CHECK (taxable_vnd >= 0),
    withheld_vnd bigint       NOT NULL CHECK (withheld_vnd >= 0),
    created_at   timestamptz  NOT NULL,
    updated_at   timestamptz  NOT NULL,
    version      bigint       NOT NULL DEFAULT 0,
    CONSTRAINT uq_tax_caregiver_period UNIQUE (caregiver_id, period)
);

CREATE TABLE penalties (
    id           uuid         PRIMARY KEY,
    subject_type varchar(15)  NOT NULL,
    subject_id   uuid         NOT NULL,
    shift_id     uuid,
    amount_vnd   bigint       NOT NULL CHECK (amount_vnd >= 0),
    reason       text         NOT NULL,
    status       varchar(15)  NOT NULL,
    created_at   timestamptz  NOT NULL,
    updated_at   timestamptz  NOT NULL,
    version      bigint       NOT NULL DEFAULT 0
);
