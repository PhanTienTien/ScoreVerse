package com.scoreverse.catalog.api.dto;

import com.scoreverse.catalog.domain.ProductEntity;
import com.scoreverse.catalog.domain.ProductType;
import java.util.List;
import java.util.UUID;

public record ProductSummaryResponse(
        UUID id,
        String slug,
        String title,
        String description,
        ProductType productType,
        boolean previewEnabled,
        List<String> tags,
        Long minPriceAmount,
        String currency
) {
}
