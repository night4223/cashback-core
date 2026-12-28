CREATE TABLE customers (
    id UUID PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_customers_email UNIQUE (email)
);

CREATE TABLE cashback_wallets (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    available_balance NUMERIC(19,2) NOT NULL DEFAULT 0.00,
    total_earned NUMERIC(19,2) NOT NULL DEFAULT 0.00,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_wallet_customer UNIQUE (customer_id),
    CONSTRAINT fk_wallet_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT ck_wallet_balance_non_negative CHECK (available_balance >= 0),
    CONSTRAINT ck_wallet_earned_non_negative CHECK (total_earned >= 0)
);

CREATE TABLE purchase_orders (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    cashback_rate NUMERIC(5,2) NOT NULL,
    cashback_amount NUMERIC(19,2) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_order_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT uk_order_customer_idempotency UNIQUE (customer_id, idempotency_key),
    CONSTRAINT ck_order_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_order_cashback_non_negative CHECK (cashback_amount >= 0),
    CONSTRAINT ck_order_rate_range CHECK (cashback_rate >= 0 AND cashback_rate <= 100)
);
CREATE INDEX idx_orders_customer_created ON purchase_orders(customer_id, created_at DESC);

CREATE TABLE cashback_entries (
    id UUID PRIMARY KEY,
    wallet_id UUID NOT NULL,
    order_id UUID NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    entry_type VARCHAR(20) NOT NULL,
    description VARCHAR(180) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_entry_wallet FOREIGN KEY (wallet_id) REFERENCES cashback_wallets(id),
    CONSTRAINT fk_entry_order FOREIGN KEY (order_id) REFERENCES purchase_orders(id),
    CONSTRAINT uk_entry_order UNIQUE (order_id),
    CONSTRAINT ck_entry_amount_positive CHECK (amount > 0)
);
CREATE INDEX idx_entries_wallet_created ON cashback_entries(wallet_id, created_at DESC);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    routing_key VARCHAR(120) NOT NULL,
    payload TEXT NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ NULL
);
CREATE INDEX idx_outbox_pending ON outbox_events(occurred_at) WHERE published_at IS NULL;
