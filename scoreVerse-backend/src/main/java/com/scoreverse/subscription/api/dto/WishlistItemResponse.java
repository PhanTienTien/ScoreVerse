package com.scoreverse.subscription.api.dto;

import com.scoreverse.subscription.domain.WishlistItemEntity;
import java.time.Instant;
import java.util.UUID;

public record WishlistItemResponse(
        UUID variantId,
        String variantSku,
        String variantTitle,
        String productTitle,
        long priceAmount,
        Instant addedAt
) {
    public static WishlistItemResponse from(WishlistItemEntity item) {
        var variant = item.getVariant();
        return new WishlistItemResponse(
                variant.getId(),
                variant.getSku(),
                variant.getTitle(),
                variant.getProduct().getTitle(),
                variant.getPriceAmount(),
                item.getCreatedAt()
        );
    }
}
