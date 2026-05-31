package com.scoreverse.catalog.api.dto;

import com.scoreverse.catalog.domain.MediaType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record CreateMediaAssetRequest(
        @NotNull MediaType mediaType,
        @NotBlank @Size(max = 1024) String storageKey,
        @Size(max = 2048) String publicUrl,
        Integer durationSeconds,
        Map<String, Object> previewConfig
) {
}
