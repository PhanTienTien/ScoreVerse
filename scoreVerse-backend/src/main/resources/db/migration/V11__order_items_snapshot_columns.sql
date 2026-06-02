-- Snapshot variant/product data at purchase time so library data is
-- permanently accurate regardless of future product/variant edits.
ALTER TABLE order_items
    ADD COLUMN variant_sku     VARCHAR(64),
    ADD COLUMN variant_title   VARCHAR(500),
    ADD COLUMN product_title   VARCHAR(500),
    ADD COLUMN product_slug    VARCHAR(255),
    ADD COLUMN instrument      VARCHAR(128),
    ADD COLUMN genre           VARCHAR(128),
    ADD COLUMN difficulty      VARCHAR(64),
    ADD COLUMN musical_key     VARCHAR(32);

-- Back-fill existing rows from current variant/product data
UPDATE order_items oi
SET
    variant_sku   = pv.sku,
    variant_title = pv.title,
    product_title = p.title,
    product_slug  = p.slug,
    instrument    = pv.instrument,
    genre         = pv.genre,
    difficulty    = pv.difficulty,
    musical_key   = pv.musical_key
FROM product_variants pv
JOIN products p ON p.id = pv.product_id
WHERE oi.variant_id = pv.id;
