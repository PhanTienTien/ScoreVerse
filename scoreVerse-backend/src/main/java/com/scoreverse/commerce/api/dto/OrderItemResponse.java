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
        return new OrderItemResponse(
                item.getId(),
                variant.getId(),
                variant.getSku(),
                variant.getTitle(),
                product.getTitle(),
                product.getSlug(),
                variant.getInstrument(),
                variant.getGenre(),
                variant.getDifficulty(),
                item.getLineType(),
                item.getQuantity(),
                item.getUnitPrice(),
                lineTotal
        );
    }
}
