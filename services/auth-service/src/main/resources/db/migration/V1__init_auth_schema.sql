CREATE SEQUENCE customer_id_seq START WITH 10100;

CREATE TABLE users (
    id                 UUID PRIMARY KEY,
    username           VARCHAR(100) NOT NULL UNIQUE,
    password_hash      VARCHAR(255) NOT NULL,
    full_name          VARCHAR(150) NOT NULL,
    email              VARCHAR(150) NOT NULL UNIQUE,
    customer_id        VARCHAR(50),  -- NULL for back-office agents
    active             BOOLEAN NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE user_roles (
    user_id            UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_name          VARCHAR(50) NOT NULL, -- 'CUSTOMER', 'AGENT'
    PRIMARY KEY (user_id, role_name)
);

CREATE UNIQUE INDEX uq_users_customer_id
    ON users (customer_id)
    WHERE customer_id IS NOT NULL;
