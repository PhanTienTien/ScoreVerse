package com.scoreverse.subscription.api.dto;

import com.scoreverse.subscription.domain.WishlistItemEntity;
import java.time.Instant;
import java.util.UUID;

public record WishlistItemResponse(
        UUID variantId,
        String variantSku,
        String variantTitle,
        String productTitle,
        String productSlug,
        long priceAmount,
        Instant addedAt
) {
    public static WishlistItemResponse from(WishlistItemEntity item) {
        var variant = item.getVariant();
        var product = variant.getProduct();
        return new WishlistItemResponse(
                variant.getId(),
                variant.getSku(),
                variant.getTitle(),
                product.getTitle(),
                product.getSlug(),
                variant.getPriceAmount(),
                item.getCreatedAt()
        );
    }
}
