CREATE TABLE riders (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255) NOT NULL,
    phone           VARCHAR(20) UNIQUE NOT NULL,
    dark_store_id   UUID,                           -- current dark store (set on online)
    status          VARCHAR(30) NOT NULL DEFAULT 'OFFLINE',
    vehicle_type    VARCHAR(20) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE deliveries (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id        UUID UNIQUE NOT NULL,   -- from Order Service (UUID as string)
    rider_id        UUID REFERENCES riders(id),
    dark_store_id   UUID NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'PENDING_ACCEPTANCE',
    attempt         INT NOT NULL DEFAULT 1,         -- FIFO attempt number
    assigned_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    accepted_at     TIMESTAMPTZ,
    picked_up_at    TIMESTAMPTZ,
    reached_at      TIMESTAMPTZ,
    delivered_at    TIMESTAMPTZ
);

CREATE INDEX idx_deliveries_order_id   ON deliveries(order_id);
CREATE INDEX idx_deliveries_rider_id   ON deliveries(rider_id);
CREATE INDEX idx_deliveries_status     ON deliveries(status);
CREATE INDEX idx_riders_status         ON riders(status);
CREATE INDEX idx_riders_dark_store     ON riders(dark_store_id);
