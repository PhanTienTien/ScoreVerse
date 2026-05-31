-- Catalog, tags, media, bundles (see docs/ERD-DESIGN.md)

CREATE TABLE products (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug             VARCHAR(255) NOT NULL,
    title            VARCHAR(500) NOT NULL,
    description      TEXT,
    product_type     VARCHAR(32)  NOT NULL,
    status           VARCHAR(32)  NOT NULL DEFAULT 'DRAFT',
    visibility       VARCHAR(32)  NOT NULL DEFAULT 'PUBLIC',
    preview_enabled  BOOLEAN      NOT NULL DEFAULT TRUE,
    search_vector    TSVECTOR,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_products_type CHECK (product_type IN (
        'SHEET_MUSIC', 'AUDIO', 'BUNDLE', 'VIDEO_STUB', 'COURSE_STUB'
    )),
    CONSTRAINT chk_products_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT chk_products_visibility CHECK (visibility IN ('PUBLIC', 'HIDDEN'))
);

CREATE UNIQUE INDEX uq_products_slug ON products (slug);
CREATE INDEX idx_products_catalog_list ON products (status, visibility);
CREATE INDEX idx_products_search_vector ON products USING GIN (search_vector);

CREATE TABLE product_variants (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id      UUID           NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    sku             VARCHAR(64)    NOT NULL,
    title           VARCHAR(500)   NOT NULL,
    price_amount    BIGINT         NOT NULL,
    currency        VARCHAR(3)     NOT NULL DEFAULT 'VND',
    instrument      VARCHAR(128),
    genre           VARCHAR(128),
    difficulty      VARCHAR(64),
    musical_key     VARCHAR(32),
    sort_order      INT            NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_product_variants_price_nonneg CHECK (price_amount >= 0),
    CONSTRAINT chk_product_variants_currency CHECK (currency = 'VND')
);

CREATE UNIQUE INDEX uq_product_variants_sku ON product_variants (sku);
CREATE INDEX idx_product_variants_product_id ON product_variants (product_id);
CREATE INDEX idx_product_variants_filters ON product_variants (instrument, genre, difficulty, musical_key);

CREATE TABLE tags (
    id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(128) NOT NULL
);

CREATE UNIQUE INDEX uq_tags_name ON tags (name);

CREATE TABLE product_tags (
    product_id UUID NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    tag_id     UUID NOT NULL REFERENCES tags (id) ON DELETE CASCADE,
    PRIMARY KEY (product_id, tag_id)
);

CREATE TABLE bundle_items (
    bundle_product_id UUID NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    child_variant_id  UUID NOT NULL REFERENCES product_variants (id) ON DELETE RESTRICT,
    sort_order        INT  NOT NULL DEFAULT 0,
    PRIMARY KEY (bundle_product_id, child_variant_id)
);

CREATE INDEX idx_bundle_items_bundle ON bundle_items (bundle_product_id);

CREATE TABLE media_assets (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id         UUID         NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    variant_id         UUID         REFERENCES product_variants (id) ON DELETE CASCADE,
    media_type         VARCHAR(64)  NOT NULL,
    storage_key        VARCHAR(1024) NOT NULL,
    public_url         VARCHAR(2048),
    duration_seconds   INT,
    preview_config     JSONB,
    processing_status  VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_media_assets_type CHECK (media_type IN (
        'PDF_ORIGINAL', 'PDF_PREVIEW_PAGE', 'AUDIO_PREVIEW', 'AUDIO_FULL',
        'THUMBNAIL', 'IMAGE_PREVIEW'
    )),
    CONSTRAINT chk_media_assets_processing CHECK (processing_status IN ('PENDING', 'READY', 'FAILED')),
    CONSTRAINT chk_media_assets_duration_nonneg CHECK (duration_seconds IS NULL OR duration_seconds >= 0)
);

CREATE INDEX idx_media_assets_resolve ON media_assets (product_id, variant_id, media_type);
CREATE INDEX idx_media_assets_processing ON media_assets (processing_status) WHERE processing_status = 'PENDING';
