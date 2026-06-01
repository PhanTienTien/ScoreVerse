package com.scoreverse.commerce.api.dto;

import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.commerce.domain.CartItemEntity;
import java.util.UUID;

public record CartLineResponse(
        UUID id,
        UUID variantId,
        String variantSku,
        String variantTitle,
        String productTitle,
        String productSlug,
        int quantity,
        Long unitPrice,
        String currency,
        Long lineTotal
) {
    public static CartLineResponse from(CartItemEntity item) {
        ProductVariantEntity variant = item.getVariant();
        long lineTotal = variant.getPriceAmount() * item.getQuantity();
        return new CartLineResponse(
                item.getId(),
                variant.getId(),
                variant.getSku(),
                variant.getTitle(),
                variant.getProduct().getTitle(),
                variant.getProduct().getSlug(),
                item.getQuantity(),
                variant.getPriceAmount(),
                variant.getCurrency(),
                lineTotal
        );
    }
}
