-- Allow AUDIO_PREVIEW_TRIM as a valid media processing job type
ALTER TABLE media_processing_jobs DROP CONSTRAINT chk_media_jobs_type;
ALTER TABLE media_processing_jobs ADD CONSTRAINT chk_media_jobs_type
    CHECK (job_type IN ('PDF_PREVIEW', 'WATERMARK_PURCHASE_PDF', 'AUDIO_PREVIEW_TRIM'));
