CREATE SEQUENCE dispute_ref_seq START WITH 1;

CREATE TABLE disputes (
    id                       UUID PRIMARY KEY,
    dispute_reference        VARCHAR(30) NOT NULL UNIQUE,
    transaction_id           UUID NOT NULL UNIQUE,
    account_id               UUID NOT NULL,
    customer_id              UUID NOT NULL,
    idempotency_key          VARCHAR(100),
    merchant_name            VARCHAR(150) NOT NULL,
    transaction_reference    VARCHAR(40) NOT NULL,
    disputed_amount          NUMERIC(19, 2) NOT NULL CHECK (disputed_amount > 0),
    currency                 CHAR(3) NOT NULL DEFAULT 'ZAR',
    reason_code              VARCHAR(50) NOT NULL CHECK (
                                 reason_code IN (
                                     'UNAUTHORIZED_TRANSACTION',
                                     'DUPLICATE_CHARGE',
                                     'GOODS_NOT_RECEIVED',
                                     'INCORRECT_AMOUNT',
                                     'CANCELLED_RECURRING'
                                 )
                             ),
    description              TEXT NOT NULL,
    status                   VARCHAR(30) NOT NULL CHECK (
                                 status IN (
                                     'SUBMITTED',
                                     'UNDER_REVIEW',
                                     'APPROVED',
                                     'REJECTED'
                                 )
                             ),
    assigned_agent_id        UUID,
    assigned_agent_username  VARCHAR(100),
    resolution_notes         TEXT,
    version                  BIGINT NOT NULL DEFAULT 0,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dispute_status_history (
    id                   UUID PRIMARY KEY,
    dispute_id           UUID NOT NULL REFERENCES disputes(id) ON DELETE CASCADE,
    from_status          VARCHAR(30), -- NULL on initial SUBMITTED creation
    to_status            VARCHAR(30) NOT NULL CHECK (
                             to_status IN (
                                 'SUBMITTED',
                                 'UNDER_REVIEW',
                                 'APPROVED',
                                 'REJECTED'
                             )
                         ),
    changed_by_id        UUID NOT NULL,
    changed_by_username  VARCHAR(100) NOT NULL,
    changed_by_role      VARCHAR(30) NOT NULL, -- 'CUSTOMER' or 'AGENT'
    notes                TEXT,
    changed_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Prevents duplicate submissions on client retries per customer
CREATE UNIQUE INDEX uq_disputes_customer_idempotency
    ON disputes (customer_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

-- Fast paginated list of a customer's own disputes
CREATE INDEX idx_disputes_customer_created
    ON disputes (customer_id, created_at DESC);

-- Fast Agent Workbench queue filtering (unassigned pool & active assignments)
CREATE INDEX idx_disputes_status_agent_created
    ON disputes (status, assigned_agent_id, created_at ASC);

-- Fast chronological timeline lookup for a single dispute
CREATE INDEX idx_dispute_history_dispute_changed
    ON dispute_status_history (dispute_id, changed_at ASC);
