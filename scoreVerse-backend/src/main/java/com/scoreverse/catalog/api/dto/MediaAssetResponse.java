package com.scoreverse.catalog.api.dto;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import java.util.Map;
import java.util.UUID;

public record MediaAssetResponse(
        UUID id,
        MediaType mediaType,
        String publicUrl,
        Integer durationSeconds,
        Map<String, Object> previewConfig,
        ProcessingStatus processingStatus
) {
    public static MediaAssetResponse from(MediaAssetEntity entity) {
        return new MediaAssetResponse(
                entity.getId(),
                entity.getMediaType(),
                entity.getPublicUrl(),
                entity.getDurationSeconds(),
                entity.getPreviewConfig(),
                entity.getProcessingStatus()
        );
    }
}
