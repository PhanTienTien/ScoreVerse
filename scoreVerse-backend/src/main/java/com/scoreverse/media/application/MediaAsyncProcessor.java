package com.scoreverse.media.application;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import com.scoreverse.catalog.infrastructure.MediaAssetRepository;
import com.scoreverse.media.domain.MediaJobStatus;
import com.scoreverse.media.domain.MediaJobType;
import com.scoreverse.media.domain.MediaProcessingJobEntity;
import com.scoreverse.media.infrastructure.MediaProcessingJobRepository;
import com.scoreverse.media.storage.ObjectStorage;
import com.scoreverse.media.storage.StorageKeyFactory;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MediaAsyncProcessor {

    private static final Logger log = LoggerFactory.getLogger(MediaAsyncProcessor.class);

    private final MediaProcessingJobRepository jobRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final ObjectStorage objectStorage;
    private final PdfPreviewProcessor pdfPreviewProcessor;
    private final StorageKeyFactory storageKeyFactory;

    public MediaAsyncProcessor(
            MediaProcessingJobRepository jobRepository,
            MediaAssetRepository mediaAssetRepository,
            ObjectStorage objectStorage,
            PdfPreviewProcessor pdfPreviewProcessor,
            StorageKeyFactory storageKeyFactory
    ) {
        this.jobRepository = jobRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.objectStorage = objectStorage;
        this.pdfPreviewProcessor = pdfPreviewProcessor;
        this.storageKeyFactory = storageKeyFactory;
    }

    @Async("mediaTaskExecutor")
    public void processPdfPreviewJob(UUID jobId) {
        try {
            runPdfPreviewJob(jobId);
        } catch (Exception e) {
            log.error("PDF preview job {} failed", jobId, e);
            markJobFailed(jobId, e.getMessage());
        }
    }

    @Transactional
    public void runPdfPreviewJob(UUID jobId) throws IOException {
        MediaProcessingJobEntity job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalStateException("Job not found: " + jobId));
        if (job.getStatus() != MediaJobStatus.QUEUED) {
            return;
        }
        job.setStatus(MediaJobStatus.RUNNING);
        jobRepository.save(job);

        MediaAssetEntity source = job.getMediaAsset();
        byte[] pdfBytes = objectStorage.open(source.getStorageKey()).readAllBytes();
        var pages = pdfPreviewProcessor.renderPreviewPages(pdfBytes);

        UUID productId = source.getProduct().getId();
        UUID variantId = source.getVariant().getId();
        Instant now = Instant.now();

        for (PdfPreviewProcessor.RenderedPage page : pages) {
            String storageKey = storageKeyFactory.buildPreviewPageKey(productId, variantId, source.getId(), page.pageNumber());
            objectStorage.store(storageKey, new java.io.ByteArrayInputStream(page.pngBytes()), page.pngBytes().length, "image/png");

            MediaAssetEntity preview = new MediaAssetEntity();
            preview.setId(UUID.randomUUID());
            preview.setProduct(source.getProduct());
            preview.setVariant(source.getVariant());
            preview.setMediaType(MediaType.PDF_PREVIEW_PAGE);
            preview.setStorageKey(storageKey);
            preview.setPreviewConfig(Map.of(
                    "sourceAssetId", source.getId().toString(),
                    "pageNumber", page.pageNumber()
            ));
            preview.setProcessingStatus(ProcessingStatus.READY);
            preview.setCreatedAt(now);
            mediaAssetRepository.save(preview);
        }

        source.setProcessingStatus(ProcessingStatus.READY);
        mediaAssetRepository.save(source);

        job.setStatus(MediaJobStatus.DONE);
        job.setFinishedAt(Instant.now());
        jobRepository.save(job);
    }

    @Transactional
    protected void markJobFailed(UUID jobId, String message) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(MediaJobStatus.FAILED);
            job.setErrorMessage(message);
            job.setFinishedAt(Instant.now());
            jobRepository.save(job);
            MediaAssetEntity asset = job.getMediaAsset();
            asset.setProcessingStatus(ProcessingStatus.FAILED);
            mediaAssetRepository.save(asset);
        });
    }
}
