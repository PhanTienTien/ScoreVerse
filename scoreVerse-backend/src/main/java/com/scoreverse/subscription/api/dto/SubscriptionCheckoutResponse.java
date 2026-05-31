package com.scoreverse.subscription.api.dto;

import java.util.UUID;

public record SubscriptionCheckoutResponse(
        UUID subscriptionId,
        UUID orderId,
        String orderNumber,
        UUID paymentId,
        String paymentUrl
) {
}
