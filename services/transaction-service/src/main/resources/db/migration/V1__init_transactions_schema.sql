CREATE TABLE accounts (
    id                 UUID PRIMARY KEY,
    customer_id        UUID NOT NULL,
    account_number     VARCHAR(20) NOT NULL UNIQUE,
    account_type       VARCHAR(30) NOT NULL CHECK (account_type IN ('GLOBAL_ONE_SAVINGS', 'CREDIT_CARD', 'MONEY_MARKET')),
    currency           CHAR(3) NOT NULL DEFAULT 'ZAR',
    current_balance    NUMERIC(19, 2) NOT NULL CHECK (current_balance >= 0),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE transactions (
    id                     UUID PRIMARY KEY,
    account_id             UUID NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    customer_id            UUID NOT NULL,
    reference_number       VARCHAR(40) NOT NULL UNIQUE,
    merchant_name          VARCHAR(150) NOT NULL,
    merchant_category      VARCHAR(50) NOT NULL CHECK (merchant_category IN ('GROCERIES', 'FUEL', 'UTILITIES', 'E_COMMERCE', 'DINING', 'TRANSPORT')),
    amount                 NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    currency               CHAR(3) NOT NULL DEFAULT 'ZAR',
    status                 VARCHAR(20) NOT NULL CHECK (status IN ('POSTED', 'PENDING', 'REVERSED')),
    transaction_timestamp  TIMESTAMPTZ NOT NULL,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_accounts_customer_id
    ON accounts (customer_id, created_at ASC);

CREATE INDEX idx_transactions_customer_timestamp
    ON transactions (customer_id, transaction_timestamp DESC);

CREATE INDEX idx_transactions_account_timestamp
    ON transactions (account_id, transaction_timestamp DESC);
