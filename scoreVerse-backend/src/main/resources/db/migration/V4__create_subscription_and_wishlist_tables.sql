-- Subscription, entitlement, wishlist (see docs/ERD-DESIGN.md)

CREATE TABLE subscription_plans (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code             VARCHAR(64)  NOT NULL,
    name             VARCHAR(255) NOT NULL,
    billing_interval VARCHAR(16)  NOT NULL,
    price_amount     BIGINT       NOT NULL,
    currency         VARCHAR(3)   NOT NULL DEFAULT 'VND',
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_subscription_plans_interval CHECK (billing_interval IN ('MONTH', 'YEAR')),
    CONSTRAINT chk_subscription_plans_price_nonneg CHECK (price_amount >= 0),
    CONSTRAINT chk_subscription_plans_currency CHECK (currency = 'VND')
);

CREATE UNIQUE INDEX uq_subscription_plans_code ON subscription_plans (code);

CREATE TABLE subscriptions (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    plan_id               UUID NOT NULL REFERENCES subscription_plans (id) ON DELETE RESTRICT,
    status                VARCHAR(32) NOT NULL DEFAULT 'PENDING_PAYMENT',
    current_period_start  TIMESTAMPTZ,
    current_period_end    TIMESTAMPTZ,
    cancel_at_period_end  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_subscriptions_status CHECK (status IN (
        'PENDING_PAYMENT', 'ACTIVE', 'CANCELLED', 'EXPIRED'
    )),
    CONSTRAINT chk_subscriptions_period CHECK (
        current_period_start IS NULL
        OR current_period_end IS NULL
        OR current_period_end > current_period_start
    )
);

CREATE INDEX idx_subscriptions_user_status ON subscriptions (user_id, status);

CREATE TABLE entitlements (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    permission    VARCHAR(64) NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    resource_id   UUID,
    source_type   VARCHAR(32) NOT NULL,
    source_id     UUID,
    valid_from    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    valid_until   TIMESTAMPTZ,
    revoked_at    TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_entitlements_permission CHECK (permission IN (
        'FULL_PDF', 'FULL_AUDIO_PRODUCT', 'FULL_AUDIO_CATALOG'
    )),
    CONSTRAINT chk_entitlements_resource_type CHECK (resource_type IN (
        'PRODUCT', 'VARIANT', 'BUNDLE', 'CATALOG'
    )),
    CONSTRAINT chk_entitlements_source_type CHECK (source_type IN (
        'ORDER', 'SUBSCRIPTION', 'ADMIN'
    )),
    CONSTRAINT chk_entitlements_catalog_resource CHECK (
        (resource_type = 'CATALOG' AND resource_id IS NULL)
        OR (resource_type <> 'CATALOG' AND resource_id IS NOT NULL)
    )
);

CREATE INDEX idx_entitlements_user_active ON entitlements (user_id)
    WHERE revoked_at IS NULL;

CREATE UNIQUE INDEX uq_entitlements_active_scope ON entitlements (
    user_id,
    permission,
    resource_type,
    COALESCE(resource_id, '00000000-0000-0000-0000-000000000000'::uuid)
) WHERE revoked_at IS NULL;

CREATE TABLE wishlist_items (
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    variant_id UUID NOT NULL REFERENCES product_variants (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, variant_id)
);
