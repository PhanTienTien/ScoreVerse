-- Commerce: cart, orders, payments (see docs/ERD-DESIGN.md, docs/STATE-MACHINES.md)

CREATE TABLE carts (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_carts_user_id ON carts (user_id);

CREATE TABLE cart_items (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cart_id    UUID NOT NULL REFERENCES carts (id) ON DELETE CASCADE,
    variant_id UUID NOT NULL REFERENCES product_variants (id) ON DELETE RESTRICT,
    quantity   INT  NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_cart_items_quantity CHECK (quantity >= 1)
);

CREATE UNIQUE INDEX uq_cart_items_cart_variant ON cart_items (cart_id, variant_id);
CREATE INDEX idx_cart_items_cart_id ON cart_items (cart_id);

CREATE TABLE orders (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number VARCHAR(32)  NOT NULL,
    user_id      UUID         NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    order_type   VARCHAR(32)  NOT NULL DEFAULT 'PURCHASE',
    status       VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
    total_amount BIGINT       NOT NULL,
    currency     VARCHAR(3)   NOT NULL DEFAULT 'VND',
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    paid_at      TIMESTAMPTZ,
    CONSTRAINT chk_orders_type CHECK (order_type IN ('PURCHASE', 'SUBSCRIPTION')),
    CONSTRAINT chk_orders_status CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'CANCELLED', 'REFUNDED')),
    CONSTRAINT chk_orders_total_nonneg CHECK (total_amount >= 0),
    CONSTRAINT chk_orders_currency CHECK (currency = 'VND')
);

CREATE UNIQUE INDEX uq_orders_order_number ON orders (order_number);
CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC);

CREATE TABLE order_items (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id          UUID NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    variant_id        UUID NOT NULL REFERENCES product_variants (id) ON DELETE RESTRICT,
    line_type         VARCHAR(32) NOT NULL DEFAULT 'VARIANT',
    bundle_product_id UUID REFERENCES products (id) ON DELETE SET NULL,
    quantity          INT  NOT NULL DEFAULT 1,
    unit_price        BIGINT NOT NULL,
    CONSTRAINT chk_order_items_line_type CHECK (line_type IN ('VARIANT', 'BUNDLE_CHILD')),
    CONSTRAINT chk_order_items_quantity CHECK (quantity >= 1),
    CONSTRAINT chk_order_items_unit_price_nonneg CHECK (unit_price >= 0)
);

CREATE INDEX idx_order_items_order_id ON order_items (order_id);

CREATE TABLE payments (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id         UUID NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    gateway          VARCHAR(32) NOT NULL DEFAULT 'VNPAY',
    gateway_txn_ref  VARCHAR(128) NOT NULL,
    status           VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    amount           BIGINT NOT NULL,
    raw_payload      JSONB,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_payments_gateway CHECK (gateway = 'VNPAY'),
    CONSTRAINT chk_payments_status CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED')),
    CONSTRAINT chk_payments_amount_nonneg CHECK (amount >= 0)
);

CREATE UNIQUE INDEX uq_payments_gateway_txn_ref ON payments (gateway_txn_ref);
CREATE INDEX idx_payments_order_id ON payments (order_id);
