-- Link orders to subscriptions for subscription checkout tracking (see docs/STATE-MACHINES.md)

ALTER TABLE orders ADD COLUMN subscription_id UUID REFERENCES subscriptions (id) ON DELETE SET NULL;

CREATE INDEX idx_orders_subscription_id ON orders (subscription_id) WHERE subscription_id IS NOT NULL;
