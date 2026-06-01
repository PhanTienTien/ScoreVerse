package com.scoreverse.catalog.api.dto;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import com.scoreverse.catalog.domain.ProductVariantEntity;
import java.util.List;
import java.util.UUID;

public record VariantResponse(
        UUID id,
        String sku,
        String title,
        Long priceAmount,
        String currency,
        String instrument,
        String genre,
        String difficulty,
        String musicalKey,
        int sortOrder,
        List<MediaAssetResponse> mediaAssets
) {
    // isAdmin=true → all assets; isAdmin=false → only public preview types that are READY
    public static VariantResponse from(ProductVariantEntity variant, List<MediaAssetEntity> assets, boolean isAdmin) {
        List<MediaAssetResponse> media = isAdmin
                ? assets.stream().map(MediaAssetResponse::from).toList()
                : assets.stream()
                        .filter(a -> a.getProcessingStatus() == ProcessingStatus.READY)
                        .filter(a -> isPublicPreviewType(a.getMediaType()))
                        .map(MediaAssetResponse::from)
                        .toList();
        return new VariantResponse(
                variant.getId(),
                variant.getSku(),
                variant.getTitle(),
                variant.getPriceAmount(),
                variant.getCurrency(),
                variant.getInstrument(),
                variant.getGenre(),
                variant.getDifficulty(),
                variant.getMusicalKey(),
                variant.getSortOrder(),
                media
        );
    }

    private static boolean isPublicPreviewType(MediaType type) {
        return type == MediaType.THUMBNAIL
                || type == MediaType.IMAGE_PREVIEW
                || type == MediaType.PDF_PREVIEW_PAGE
                || type == MediaType.AUDIO_PREVIEW
                || type == MediaType.AUDIO_FULL; // ID exposed; content gated by /stream endpoint
    }
}
