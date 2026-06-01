package com.scoreverse.media.application;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import com.scoreverse.catalog.infrastructure.MediaAssetRepository;
import com.scoreverse.media.domain.MediaJobStatus;
import com.scoreverse.media.domain.MediaProcessingJobEntity;
import com.scoreverse.media.infrastructure.MediaProcessingJobRepository;
import com.scoreverse.media.storage.ObjectStorage;
import com.scoreverse.media.storage.StorageKeyFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Executes PDF preview jobs in its own @Transactional context.
 * Separated from MediaAsyncProcessor so that @Async + @Transactional
 * work correctly — self-invocation inside @Async bypasses the Spring proxy,
 * preventing @Transactional from opening a proper Hibernate session.
 */
@Service
public class MediaJobExecutor {

    private final MediaProcessingJobRepository jobRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final ObjectStorage objectStorage;
    private final PdfPreviewProcessor pdfPreviewProcessor;
    private final StorageKeyFactory storageKeyFactory;

    public MediaJobExecutor(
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
            String storageKey = storageKeyFactory.buildPreviewPageKey(
                    productId, variantId, source.getId(), page.pageNumber());
            objectStorage.store(
                    storageKey,
                    new ByteArrayInputStream(page.pngBytes()),
                    page.pngBytes().length,
                    "image/png"
            );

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
    public void markJobFailed(UUID jobId, String errorMessage) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(MediaJobStatus.FAILED);
            job.setErrorMessage(errorMessage);
            job.setFinishedAt(Instant.now());
            jobRepository.save(job);

            MediaAssetEntity asset = mediaAssetRepository.findById(job.getMediaAsset().getId())
                    .orElse(null);
            if (asset != null) {
                asset.setProcessingStatus(ProcessingStatus.FAILED);
                mediaAssetRepository.save(asset);
            }
        });
    }
}
