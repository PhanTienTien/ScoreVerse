package com.scoreverse.commerce.api.dto;

import com.scoreverse.commerce.domain.OrderItemEntity;
import com.scoreverse.commerce.domain.OrderLineType;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        UUID variantId,
        String variantSku,
        String variantTitle,
        String productTitle,
        String productSlug,
        String instrument,
        String genre,
        String difficulty,
        OrderLineType lineType,
        int quantity,
        Long unitPrice,
        Long lineTotal
) {
    public static OrderItemResponse from(OrderItemEntity item) {
        var variant = item.getVariant();
        var product = variant.getProduct();
        long lineTotal = item.getUnitPrice() * item.getQuantity();
        // Prefer snapshot columns; fall back to live JPA data for legacy rows
        String sku        = item.getVariantSku()   != null ? item.getVariantSku()   : variant.getSku();
        String vTitle     = item.getVariantTitle()  != null ? item.getVariantTitle()  : variant.getTitle();
        String pTitle     = item.getProductTitle()  != null ? item.getProductTitle()  : product.getTitle();
        String pSlug      = item.getProductSlug()   != null ? item.getProductSlug()   : product.getSlug();
        String inst       = item.getInstrument()    != null ? item.getInstrument()    : variant.getInstrument();
        String genre      = item.getGenre()         != null ? item.getGenre()         : variant.getGenre();
        String difficulty = item.getDifficulty()    != null ? item.getDifficulty()    : variant.getDifficulty();
        return new OrderItemResponse(
                item.getId(),
                variant.getId(),
                sku,
                vTitle,
                pTitle,
                pSlug,
                inst,
                genre,
                difficulty,
                item.getLineType(),
                item.getQuantity(),
                item.getUnitPrice(),
                lineTotal
        );
    }
}
