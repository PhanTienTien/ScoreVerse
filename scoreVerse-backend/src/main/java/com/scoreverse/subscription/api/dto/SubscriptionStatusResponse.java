package com.scoreverse.subscription.api.dto;

import com.scoreverse.subscription.domain.BillingInterval;
import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import java.time.Instant;
import java.util.UUID;

public record SubscriptionStatusResponse(
        UUID id,
        String planCode,
        String planName,
        BillingInterval billingInterval,
        SubscriptionStatus status,
        Instant currentPeriodStart,
        Instant currentPeriodEnd,
        boolean cancelAtPeriodEnd
) {
    public static SubscriptionStatusResponse from(SubscriptionEntity sub) {
        return new SubscriptionStatusResponse(
                sub.getId(),
                sub.getPlan().getCode(),
                sub.getPlan().getName(),
                sub.getPlan().getBillingInterval(),
                sub.getStatus(),
                sub.getCurrentPeriodStart(),
                sub.getCurrentPeriodEnd(),
                sub.isCancelAtPeriodEnd()
        );
    }
}
