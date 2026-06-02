CREATE TABLE product_view_events (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID        NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    viewed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_product_view_events_product   ON product_view_events(product_id);
CREATE INDEX idx_product_view_events_viewed_at ON product_view_events(viewed_at DESC);
