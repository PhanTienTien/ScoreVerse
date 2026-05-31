package com.scoreverse.commerce.api.dto;

import com.scoreverse.commerce.domain.OrderEntity;
import com.scoreverse.commerce.domain.OrderItemEntity;
import com.scoreverse.commerce.domain.OrderStatus;
import com.scoreverse.commerce.domain.OrderType;
import com.scoreverse.commerce.domain.PaymentEntity;
import com.scoreverse.commerce.domain.PaymentStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderDetailResponse(
        UUID id,
        String orderNumber,
        OrderType orderType,
        OrderStatus status,
        Long totalAmount,
        String currency,
        Instant createdAt,
        Instant paidAt,
        List<OrderItemResponse> items,
        PaymentSummary payment
) {
    public record PaymentSummary(UUID id, PaymentStatus status, Long amount, String gatewayTxnRef) {
        public static PaymentSummary from(PaymentEntity payment) {
            return new PaymentSummary(
                    payment.getId(),
                    payment.getStatus(),
                    payment.getAmount(),
                    payment.getGatewayTxnRef()
            );
        }
    }

    public static OrderDetailResponse from(OrderEntity order, List<OrderItemEntity> items, PaymentEntity payment) {
        return new OrderDetailResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getOrderType(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCurrency(),
                order.getCreatedAt(),
                order.getPaidAt(),
                items.stream().map(OrderItemResponse::from).toList(),
                payment != null ? PaymentSummary.from(payment) : null
        );
    }
}
