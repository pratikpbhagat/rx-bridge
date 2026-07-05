-- RxBridge Dispensing System — initial schema
-- Mirrors apps/patient-system's `orders` via the internal API contract only —
-- no cross-database foreign key, per the architecture doc's decoupling principle.

CREATE TABLE dispensing_staff_users (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email             VARCHAR(255) NOT NULL UNIQUE,
    password_hash     VARCHAR(255) NOT NULL,
    full_name         VARCHAR(255) NOT NULL,
    role              VARCHAR(32) NOT NULL CHECK (role IN ('DISPENSER', 'MANAGER', 'DEVELOPER')),
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE dispensing_orders (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    external_order_reference VARCHAR(64) NOT NULL UNIQUE, -- patient-side orders.id, received via API only
    external_prescription_reference VARCHAR(64) NOT NULL,
    treatment_name           VARCHAR(255) NOT NULL,
    dosage_instructions       TEXT NOT NULL,
    shipping_name             VARCHAR(255) NOT NULL,
    shipping_address          TEXT NOT NULL,
    status                    VARCHAR(32) NOT NULL DEFAULT 'received'
                              CHECK (status IN ('received', 'labeled', 'dispatched', 'delivered', 'cancelled')),
    received_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE labels (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dispensing_order_id   UUID NOT NULL REFERENCES dispensing_orders(id),
    label_data            JSONB NOT NULL,
    generated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    printed_at            TIMESTAMPTZ
);

CREATE TABLE dispatches (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dispensing_order_id   UUID NOT NULL REFERENCES dispensing_orders(id),
    courier               VARCHAR(64) NOT NULL,
    tracking_number       VARCHAR(128) NOT NULL,
    dispatched_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    delivery_status       VARCHAR(32) NOT NULL DEFAULT 'in_transit'
                          CHECK (delivery_status IN ('in_transit', 'delivered', 'failed', 'returned'))
);

CREATE TABLE inventory (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sku                 VARCHAR(64) NOT NULL UNIQUE,
    description         VARCHAR(255) NOT NULL,
    quantity_on_hand    INTEGER NOT NULL DEFAULT 0,
    reorder_threshold   INTEGER NOT NULL DEFAULT 0,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Audit log: every mutation to dispensing data, actor + before/after state.
CREATE TABLE audit_log (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id       VARCHAR(128) NOT NULL,
    actor_role     VARCHAR(32) NOT NULL,
    action         VARCHAR(64) NOT NULL,
    entity_type    VARCHAR(64) NOT NULL,
    entity_id      VARCHAR(128) NOT NULL,
    before_state   JSONB,
    after_state    JSONB,
    "timestamp"    TIMESTAMPTZ NOT NULL DEFAULT now(),
    ip_address     VARCHAR(64)
);

-- Session/access log, separate from business audit log per Section 5.
CREATE TABLE access_log (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id      VARCHAR(128),
    actor_role    VARCHAR(32),
    method        VARCHAR(8) NOT NULL,
    path          VARCHAR(512) NOT NULL,
    status_code   INTEGER,
    ip_address    VARCHAR(64),
    "timestamp"   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------------
-- Row-Level Security: DB-layer backstop behind Spring Security method checks.
-- The application sets `app.current_role` / `app.current_actor_id` session
-- variables per-request (see RlsSessionFilter). Only DISPENSER/MANAGER/
-- DEVELOPER roles (and the internal-API-key service principal, role=SERVICE)
-- may touch dispensing data.
-- ---------------------------------------------------------------------------

-- FORCE is required because the application connects as the table owner in
-- this single-role local setup; without FORCE, RLS is bypassed for owners.
ALTER TABLE dispensing_orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE dispensing_orders FORCE ROW LEVEL SECURITY;
ALTER TABLE labels ENABLE ROW LEVEL SECURITY;
ALTER TABLE labels FORCE ROW LEVEL SECURITY;
ALTER TABLE dispatches ENABLE ROW LEVEL SECURITY;
ALTER TABLE dispatches FORCE ROW LEVEL SECURITY;
ALTER TABLE inventory ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventory FORCE ROW LEVEL SECURITY;

CREATE POLICY dispensing_orders_staff_access ON dispensing_orders
    USING (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'))
    WITH CHECK (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'));

CREATE POLICY labels_staff_access ON labels
    USING (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'))
    WITH CHECK (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'));

CREATE POLICY dispatches_staff_access ON dispatches
    USING (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'))
    WITH CHECK (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'));

CREATE POLICY inventory_staff_access ON inventory
    USING (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'))
    WITH CHECK (current_setting('app.current_role', true) IN ('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE'));

CREATE INDEX idx_dispensing_orders_status ON dispensing_orders(status);
CREATE INDEX idx_labels_order ON labels(dispensing_order_id);
CREATE INDEX idx_dispatches_order ON dispatches(dispensing_order_id);
CREATE INDEX idx_audit_log_entity ON audit_log(entity_type, entity_id);
