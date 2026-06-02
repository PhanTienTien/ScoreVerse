package com.scoreverse.catalog.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductType;
import com.scoreverse.catalog.domain.ProductVisibility;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductSummaryResponse(
        UUID id,
        String slug,
        String title,
        String description,
        ProductType productType,
        boolean previewEnabled,
        String liturgicalPosition,
        List<String> tags,
        Long minPriceAmount,
        String currency,
        String thumbnailUrl,
        UUID firstVariantId,
        // Admin-only fields (null in public API)
        ProductStatus status,
        ProductVisibility visibility,
        Instant updatedAt
) {
}
