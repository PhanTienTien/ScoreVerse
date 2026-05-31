package com.scoreverse.commerce.api.dto;

import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.commerce.domain.CartItemEntity;
import java.util.UUID;

public record CartLineResponse(
        UUID lineId,
        UUID variantId,
        String sku,
        String title,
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
                item.getQuantity(),
                variant.getPriceAmount(),
                variant.getCurrency(),
                lineTotal
        );
    }
}
