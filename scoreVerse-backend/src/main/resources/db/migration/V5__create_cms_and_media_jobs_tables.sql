-- CMS lite & async media jobs (see docs/ERD-DESIGN.md)

CREATE TABLE cms_pages (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug         VARCHAR(255) NOT NULL,
    page_type    VARCHAR(32)  NOT NULL,
    title        VARCHAR(500) NOT NULL,
    body         TEXT,
    metadata     JSONB,
    published    BOOLEAN      NOT NULL DEFAULT FALSE,
    published_at TIMESTAMPTZ,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_cms_pages_type CHECK (page_type IN ('ABOUT', 'BLOG', 'LANDING'))
);

CREATE UNIQUE INDEX uq_cms_pages_slug ON cms_pages (slug);
CREATE INDEX idx_cms_pages_published ON cms_pages (published, page_type) WHERE published = TRUE;

CREATE TABLE media_processing_jobs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    media_asset_id  UUID NOT NULL REFERENCES media_assets (id) ON DELETE CASCADE,
    job_type        VARCHAR(64) NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'QUEUED',
    error_message   TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    finished_at     TIMESTAMPTZ,
    CONSTRAINT chk_media_jobs_type CHECK (job_type IN (
        'PDF_PREVIEW', 'WATERMARK_PURCHASE_PDF'
    )),
    CONSTRAINT chk_media_jobs_status CHECK (status IN (
        'QUEUED', 'RUNNING', 'DONE', 'FAILED'
    ))
);

CREATE INDEX idx_media_jobs_asset_status ON media_processing_jobs (media_asset_id, status);
