package com.scoreverse.commerce.api.dto;

import java.util.UUID;

public record CheckoutResponse(
        UUID orderId,
        String orderNumber,
        UUID paymentId,
        String vnpayPaymentUrl
) {
}
