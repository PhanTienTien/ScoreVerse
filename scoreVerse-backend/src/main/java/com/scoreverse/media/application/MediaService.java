package com.scoreverse.media.application;

import com.scoreverse.catalog.api.dto.MediaAssetResponse;
import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import com.scoreverse.catalog.infrastructure.MediaAssetRepository;
import com.scoreverse.catalog.infrastructure.ProductVariantRepository;
import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.media.domain.MediaJobStatus;
import com.scoreverse.media.domain.MediaJobType;
import com.scoreverse.media.domain.MediaProcessingJobEntity;
import com.scoreverse.media.infrastructure.MediaProcessingJobRepository;
import com.scoreverse.media.storage.MediaStorageProperties;
import com.scoreverse.media.storage.ObjectStorage;
import com.scoreverse.media.storage.StorageKeyFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaService {

    private static final Set<MediaType> UPLOADABLE_TYPES = Set.of(
            MediaType.PDF_ORIGINAL,
            MediaType.AUDIO_PREVIEW,
            MediaType.AUDIO_FULL,
            MediaType.THUMBNAIL,
            MediaType.IMAGE_PREVIEW
    );

    private final ProductVariantRepository variantRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final MediaProcessingJobRepository jobRepository;
    private final ObjectStorage objectStorage;
    private final StorageKeyFactory storageKeyFactory;
    private final MediaStorageProperties storageProperties;
    private final MediaAsyncProcessor mediaAsyncProcessor;
    private final AccessDecisionService accessDecisionService;
    private final MediaContentDelivery mediaContentDelivery;
    private final PdfDownloadWatermarkService pdfDownloadWatermarkService;

    @PersistenceContext
    private EntityManager entityManager;

    public MediaService(
            ProductVariantRepository variantRepository,
            MediaAssetRepository mediaAssetRepository,
            MediaProcessingJobRepository jobRepository,
            ObjectStorage objectStorage,
            StorageKeyFactory storageKeyFactory,
            MediaStorageProperties storageProperties,
            MediaAsyncProcessor mediaAsyncProcessor,
            AccessDecisionService accessDecisionService,
            MediaContentDelivery mediaContentDelivery,
            PdfDownloadWatermarkService pdfDownloadWatermarkService
    ) {
        this.variantRepository = variantRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.jobRepository = jobRepository;
        this.objectStorage = objectStorage;
        this.storageKeyFactory = storageKeyFactory;
        this.storageProperties = storageProperties;
        this.mediaAsyncProcessor = mediaAsyncProcessor;
        this.accessDecisionService = accessDecisionService;
        this.mediaContentDelivery = mediaContentDelivery;
        this.pdfDownloadWatermarkService = pdfDownloadWatermarkService;
    }

    @Transactional
    public MediaAssetResponse uploadVariantMedia(UUID variantId, MediaType mediaType, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "File is required");
        }
        if (!UPLOADABLE_TYPES.contains(mediaType)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Unsupported media type for upload");
        }

        ProductVariantEntity variant = variantRepository.findById(variantId)
                .orElseThrow(() -> notFound("Variant not found"));

        String extension = StorageKeyFactory.extensionFor(mediaType, file.getOriginalFilename());
        String storageKey = storageKeyFactory.buildOriginalKey(
                variant.getProduct().getId(),
                variant.getId(),
                extension
        );

        try (InputStream inputStream = file.getInputStream()) {
            objectStorage.store(storageKey, inputStream, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Failed to read uploaded file");
        }

        // PDF_ORIGINAL and AUDIO_PREVIEW both require async post-processing
        boolean needsAsyncProcessing = (mediaType == MediaType.PDF_ORIGINAL || mediaType == MediaType.AUDIO_PREVIEW);

        MediaAssetEntity asset = new MediaAssetEntity();
        asset.setId(UUID.randomUUID());
        asset.setProduct(variant.getProduct());
        asset.setVariant(variant);
        asset.setMediaType(mediaType);
        asset.setStorageKey(storageKey);
        asset.setProcessingStatus(needsAsyncProcessing ? ProcessingStatus.PENDING : ProcessingStatus.READY);
        asset.setCreatedAt(Instant.now());
        // Public URL is set immediately only for preview types that don't need processing
        if (isPublicPreviewType(mediaType) && !needsAsyncProcessing) {
            asset.setPublicUrl(buildPublicUrl(asset.getId()));
        }
        mediaAssetRepository.save(asset);

        if (needsAsyncProcessing) {
            MediaJobType jobType = (mediaType == MediaType.PDF_ORIGINAL)
                    ? MediaJobType.PDF_PREVIEW
                    : MediaJobType.AUDIO_PREVIEW_TRIM;

            MediaProcessingJobEntity job = new MediaProcessingJobEntity();
            job.setId(UUID.randomUUID());
            job.setMediaAsset(asset);
            job.setJobType(jobType);
            job.setStatus(MediaJobStatus.QUEUED);
            job.setCreatedAt(Instant.now());
            jobRepository.save(job);

            // Schedule async processing AFTER the transaction commits so the
            // job record is visible to the async thread's own transaction.
            UUID jobId = job.getId();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    if (jobType == MediaJobType.PDF_PREVIEW) {
                        mediaAsyncProcessor.processPdfPreviewJob(jobId);
                    } else {
                        mediaAsyncProcessor.processAudioPreviewTrimJob(jobId);
                    }
                }
            });
        }

        return MediaAssetResponse.from(asset);
    }

    @Transactional
    public void deleteMediaAsset(UUID assetId) {
        MediaAssetEntity asset = mediaAssetRepository.findById(assetId)
                .orElseThrow(() -> notFound("Media asset not found"));

        // When deleting PDF_ORIGINAL, cascade-remove its generated preview pages
        if (asset.getMediaType() == MediaType.PDF_ORIGINAL) {
            List<MediaAssetEntity> previewPages =
                    mediaAssetRepository.findPdfPreviewPagesBySourceAssetId(assetId.toString());
            for (MediaAssetEntity page : previewPages) {
                jobRepository.deleteByMediaAssetId(page.getId());
                try { objectStorage.delete(page.getStorageKey()); } catch (Exception ignored) {}
                mediaAssetRepository.delete(page);
            }
        }

        // Remove processing jobs first to satisfy FK constraint
        jobRepository.deleteByMediaAssetId(assetId);

        // Best-effort storage cleanup — don't fail if file is already gone
        try {
            objectStorage.delete(asset.getStorageKey());
        } catch (Exception ignored) {
        }

        mediaAssetRepository.delete(asset);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<?> servePreview(UUID assetId, String rangeHeader) {
        MediaAssetEntity asset = requireAsset(assetId);
        UUID userId = accessDecisionService.currentUserIdOrNull();
        UserRole role = accessDecisionService.currentRoleOrNull();
        if (!accessDecisionService.isAllowed(MediaAccessAction.VIEW_PREVIEW, asset, userId, role)) {
            throw forbidden("Preview not available");
        }
        if (asset.getProcessingStatus() != ProcessingStatus.READY) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Asset is not ready");
        }
        String contentType = MediaContentDelivery.contentTypeForStorageKey(asset.getStorageKey());
        return mediaContentDelivery.deliver(asset.getStorageKey(), contentType, rangeHeader, false);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<?> serveStream(UUID assetId, String rangeHeader) {
        MediaAssetEntity asset = requireAsset(assetId);
        UUID userId = accessDecisionService.currentUserIdOrNull();
        UserRole role = accessDecisionService.currentRoleOrNull();
        if (!accessDecisionService.isAllowed(MediaAccessAction.STREAM_FULL_AUDIO, asset, userId, role)) {
            throw forbidden("Streaming not allowed");
        }
        if (asset.getProcessingStatus() != ProcessingStatus.READY) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Asset is not ready");
        }
        String contentType = MediaContentDelivery.contentTypeForStorageKey(asset.getStorageKey());
        return mediaContentDelivery.deliver(asset.getStorageKey(), contentType, rangeHeader, true);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<?> serveDownloadByVariant(UUID variantId) {
        MediaAssetEntity asset = mediaAssetRepository
                .findFirstByVariantIdAndMediaTypeAndProcessingStatus(
                        variantId, MediaType.PDF_ORIGINAL, ProcessingStatus.READY)
                .orElseThrow(() -> notFound("No PDF available for this variant"));
        UUID userId = accessDecisionService.currentUserIdOrNull();
        UserRole role = accessDecisionService.currentRoleOrNull();
        if (!accessDecisionService.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, userId, role)) {
            throw forbidden("Download not allowed");
        }
        String userEmail = accessDecisionService.currentEmailOrNull();
        String orderNumber = lookupOrderNumber(userId, variantId);
        try (InputStream pdfStream = objectStorage.open(asset.getStorageKey())) {
            byte[] watermarked = pdfDownloadWatermarkService.applyUserWatermark(pdfStream, userEmail, orderNumber);
            return ResponseEntity.ok()
                    .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                    .contentLength(watermarked.length)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"score.pdf\"")
                    .body(watermarked);
        } catch (IOException e) {
            throw new ApiException(ErrorCode.PROCESSING_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to process PDF for download");
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<?> serveDownload(UUID assetId) {
        MediaAssetEntity asset = requireAsset(assetId);
        UUID userId = accessDecisionService.currentUserIdOrNull();
        UserRole role = accessDecisionService.currentRoleOrNull();
        if (!accessDecisionService.isAllowed(MediaAccessAction.DOWNLOAD_FULL_PDF, asset, userId, role)) {
            throw forbidden("Download not allowed");
        }
        if (asset.getProcessingStatus() != ProcessingStatus.READY) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Asset is not ready");
        }
        String userEmail = accessDecisionService.currentEmailOrNull();
        UUID variantId = asset.getVariant() != null ? asset.getVariant().getId() : null;
        String orderNumber = lookupOrderNumber(userId, variantId);
        try (InputStream pdfStream = objectStorage.open(asset.getStorageKey())) {
            byte[] watermarked = pdfDownloadWatermarkService.applyUserWatermark(pdfStream, userEmail, orderNumber);
            return ResponseEntity.ok()
                    .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                    .contentLength(watermarked.length)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"score.pdf\"")
                    .body(watermarked);
        } catch (IOException e) {
            throw new ApiException(ErrorCode.PROCESSING_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to process PDF for download");
        }
    }

    private String lookupOrderNumber(UUID userId, UUID variantId) {
        if (userId == null || variantId == null) return null;
        try {
            Object result = entityManager.createNativeQuery(
                    "SELECT o.order_number FROM entitlements e " +
                    "JOIN orders o ON o.id = e.source_id " +
                    "WHERE e.user_id = :userId " +
                    "AND e.resource_id = :variantId " +
                    "AND e.source_type = 'ORDER' " +
                    "AND e.revoked_at IS NULL " +
                    "ORDER BY e.created_at DESC " +
                    "LIMIT 1")
                    .setParameter("userId", userId)
                    .setParameter("variantId", variantId)
                    .getSingleResult();
            return result != null ? result.toString() : null;
        } catch (NoResultException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private String buildPublicUrl(UUID assetId) {
        return storageProperties.getPublicBaseUrl() + "/api/v1/media/" + assetId + "/preview";
    }

    private static boolean isPublicPreviewType(MediaType type) {
        return type == MediaType.AUDIO_PREVIEW
                || type == MediaType.THUMBNAIL
                || type == MediaType.IMAGE_PREVIEW;
    }

    private MediaAssetEntity requireAsset(UUID assetId) {
        return mediaAssetRepository.findById(assetId).orElseThrow(() -> notFound("Media asset not found"));
    }

    private static ApiException notFound(String message) {
        return new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, message);
    }

    private static ApiException forbidden(String message) {
        return new ApiException(ErrorCode.AUTH_FORBIDDEN, HttpStatus.FORBIDDEN, message);
    }
}
