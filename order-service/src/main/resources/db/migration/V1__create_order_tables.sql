CREATE TABLE orders (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL,
    dark_store_id     UUID NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    total_amount      DECIMAL(10,2) NOT NULL,
    address_id        UUID NOT NULL,
    address_snapshot  JSONB NOT NULL,
    failure_reason    VARCHAR(50),
    workflow_id       VARCHAR(255) UNIQUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE order_items (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id         UUID NOT NULL REFERENCES orders(id),
    product_id       VARCHAR(255) NOT NULL,
    quantity         INT NOT NULL CHECK (quantity > 0),
    unit_price       DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
    line_total       DECIMAL(10,2) NOT NULL CHECK (line_total >= 0)
);

CREATE INDEX idx_orders_user_id    ON orders(user_id);
CREATE INDEX idx_orders_status     ON orders(status);
CREATE INDEX idx_orders_dark_store ON orders(dark_store_id);
CREATE INDEX idx_order_items_order ON order_items(order_id);
