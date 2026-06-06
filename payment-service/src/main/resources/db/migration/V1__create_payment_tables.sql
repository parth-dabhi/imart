CREATE TABLE payments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id            UUID NOT NULL,
    user_id             UUID NOT NULL,
    amount              DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    currency            VARCHAR(3) NOT NULL DEFAULT 'INR',
    status              VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    payment_method      VARCHAR(20),
    
    gateway_name        VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    gateway_order_id    VARCHAR(100),
    gateway_payment_id  VARCHAR(100),
    gateway_signature   VARCHAR(255),
    
    idempotency_key     VARCHAR(100) NOT NULL UNIQUE,
    failure_reason      TEXT,
    gateway_response    JSONB,
    
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE refunds (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID NOT NULL REFERENCES payments(id),
    order_id            UUID NOT NULL,
    amount              DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    status              VARCHAR(20) NOT NULL DEFAULT 'INITIATED',
    
    gateway_refund_id   VARCHAR(100),
    reason              TEXT,
    gateway_response    JSONB,
    
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_payments_order_id        ON payments(order_id);
CREATE INDEX idx_payments_user_id         ON payments(user_id);
CREATE INDEX idx_payments_status          ON payments(status);
CREATE INDEX idx_payments_gateway_order   ON payments(gateway_order_id);
CREATE INDEX idx_payments_idempotency     ON payments(idempotency_key);

CREATE INDEX idx_refunds_payment_id ON refunds(payment_id);
CREATE INDEX idx_refunds_order_id   ON refunds(order_id);
CREATE INDEX idx_refunds_status     ON refunds(status);
