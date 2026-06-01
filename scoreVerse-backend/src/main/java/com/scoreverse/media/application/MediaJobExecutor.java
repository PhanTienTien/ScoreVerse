package com.scoreverse.media.application;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import com.scoreverse.catalog.infrastructure.MediaAssetRepository;
import com.scoreverse.media.domain.MediaJobStatus;
import com.scoreverse.media.domain.MediaProcessingJobEntity;
import com.scoreverse.media.infrastructure.MediaProcessingJobRepository;
import com.scoreverse.media.storage.MediaStorageProperties;
import com.scoreverse.media.storage.ObjectStorage;
import com.scoreverse.media.storage.StorageKeyFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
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
    private final FfmpegAudioProcessor ffmpegAudioProcessor;
    private final MediaStorageProperties storageProperties;

    public MediaJobExecutor(
            MediaProcessingJobRepository jobRepository,
            MediaAssetRepository mediaAssetRepository,
            ObjectStorage objectStorage,
            PdfPreviewProcessor pdfPreviewProcessor,
            StorageKeyFactory storageKeyFactory,
            FfmpegAudioProcessor ffmpegAudioProcessor,
            MediaStorageProperties storageProperties
    ) {
        this.jobRepository = jobRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.objectStorage = objectStorage;
        this.pdfPreviewProcessor = pdfPreviewProcessor;
        this.storageKeyFactory = storageKeyFactory;
        this.ffmpegAudioProcessor = ffmpegAudioProcessor;
        this.storageProperties = storageProperties;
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
            preview.setPublicUrl(storageProperties.getPublicBaseUrl() + "/api/v1/media/" + preview.getId() + "/preview");
            mediaAssetRepository.save(preview);
        }

        // Auto-generate THUMBNAIL from page 1 if the variant has none yet
        if (!pages.isEmpty()) {
            boolean hasThumbnail = !mediaAssetRepository
                    .findByProductIdAndVariantIdAndMediaType(productId, variantId, MediaType.THUMBNAIL)
                    .isEmpty();
            if (!hasThumbnail) {
                byte[] thumbBytes = pages.get(0).pngBytes();
                String thumbKey = storageKeyFactory.buildThumbnailKey(productId, variantId, source.getId());
                objectStorage.store(thumbKey, new ByteArrayInputStream(thumbBytes), thumbBytes.length, "image/png");

                MediaAssetEntity thumbnail = new MediaAssetEntity();
                thumbnail.setId(UUID.randomUUID());
                thumbnail.setProduct(source.getProduct());
                thumbnail.setVariant(source.getVariant());
                thumbnail.setMediaType(MediaType.THUMBNAIL);
                thumbnail.setStorageKey(thumbKey);
                thumbnail.setProcessingStatus(ProcessingStatus.READY);
                thumbnail.setCreatedAt(now);
                thumbnail.setPublicUrl(storageProperties.getPublicBaseUrl() + "/api/v1/media/" + thumbnail.getId() + "/preview");
                mediaAssetRepository.save(thumbnail);
            }
        }

        source.setProcessingStatus(ProcessingStatus.READY);
        mediaAssetRepository.save(source);

        job.setStatus(MediaJobStatus.DONE);
        job.setFinishedAt(Instant.now());
        jobRepository.save(job);
    }

    @Transactional
    public void runAudioPreviewTrimJob(UUID jobId) throws IOException, InterruptedException {
        MediaProcessingJobEntity job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalStateException("Job not found: " + jobId));
        if (job.getStatus() != MediaJobStatus.QUEUED) {
            return;
        }
        job.setStatus(MediaJobStatus.RUNNING);
        jobRepository.save(job);

        MediaAssetEntity source = job.getMediaAsset();
        Path sourcePath = objectStorage.resolvePath(source.getStorageKey());

        double totalSeconds = ffmpegAudioProcessor.readDurationSeconds(sourcePath);
        double previewSeconds = totalSeconds / 3.0;

        byte[] trimmedBytes = ffmpegAudioProcessor.trimToSeconds(sourcePath, previewSeconds);

        // Overwrite the original file in-place with the trimmed version
        objectStorage.store(
                source.getStorageKey(),
                new ByteArrayInputStream(trimmedBytes),
                trimmedBytes.length,
                "audio/mpeg"
        );

        source.setProcessingStatus(ProcessingStatus.READY);
        source.setDurationSeconds((int) Math.round(previewSeconds));
        source.setPublicUrl(storageProperties.getPublicBaseUrl() + "/api/v1/media/" + source.getId() + "/preview");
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
