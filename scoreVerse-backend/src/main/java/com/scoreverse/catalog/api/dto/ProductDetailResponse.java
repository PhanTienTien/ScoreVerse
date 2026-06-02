package com.scoreverse.catalog.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.scoreverse.catalog.domain.ProductEntity;
import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductType;
import com.scoreverse.catalog.domain.ProductVisibility;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductDetailResponse(
        UUID id,
        String slug,
        String title,
        String description,
        ProductType productType,
        ProductStatus status,
        ProductVisibility visibility,
        boolean previewEnabled,
        String liturgicalPosition,
        List<String> tags,
        List<VariantResponse> variants,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductDetailResponse from(
            ProductEntity product,
            List<String> tags,
            List<VariantResponse> variants,
            boolean includeAdminFields
    ) {
        return new ProductDetailResponse(
                product.getId(),
                product.getSlug(),
                product.getTitle(),
                product.getDescription(),
                product.getProductType(),
                includeAdminFields ? product.getStatus() : null,
                includeAdminFields ? product.getVisibility() : null,
                product.isPreviewEnabled(),
                product.getLiturgicalPosition(),
                tags,
                variants,
                includeAdminFields ? product.getCreatedAt() : null,
                includeAdminFields ? product.getUpdatedAt() : null
        );
    }
}
