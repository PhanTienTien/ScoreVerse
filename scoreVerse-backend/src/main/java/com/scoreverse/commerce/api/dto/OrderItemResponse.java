package com.scoreverse.commerce.api.dto;

import com.scoreverse.commerce.domain.OrderItemEntity;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        UUID variantId,
        String sku,
        String title,
        int quantity,
        Long unitPrice,
        Long lineTotal
) {
    public static OrderItemResponse from(OrderItemEntity item) {
        long lineTotal = item.getUnitPrice() * item.getQuantity();
        return new OrderItemResponse(
                item.getId(),
                item.getVariant().getId(),
                item.getVariant().getSku(),
                item.getVariant().getTitle(),
                item.getQuantity(),
                item.getUnitPrice(),
                lineTotal
        );
    }
}
