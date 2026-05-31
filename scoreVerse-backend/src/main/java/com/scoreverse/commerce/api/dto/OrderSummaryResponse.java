package com.scoreverse.commerce.api.dto;

import com.scoreverse.commerce.domain.OrderEntity;
import com.scoreverse.commerce.domain.OrderStatus;
import com.scoreverse.commerce.domain.OrderType;
import java.time.Instant;
import java.util.UUID;

public record OrderSummaryResponse(
        UUID id,
        String orderNumber,
        OrderType orderType,
        OrderStatus status,
        Long totalAmount,
        String currency,
        Instant createdAt,
        Instant paidAt
) {
    public static OrderSummaryResponse from(OrderEntity order) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getOrderType(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCurrency(),
                order.getCreatedAt(),
                order.getPaidAt()
        );
    }
}
