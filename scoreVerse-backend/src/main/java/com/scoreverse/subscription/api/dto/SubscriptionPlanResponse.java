package com.scoreverse.subscription.api.dto;

import com.scoreverse.subscription.domain.BillingInterval;
import com.scoreverse.subscription.domain.SubscriptionPlanEntity;
import java.util.UUID;

public record SubscriptionPlanResponse(
        UUID id,
        String code,
        String name,
        BillingInterval billingInterval,
        long priceAmount,
        String currency
) {
    public static SubscriptionPlanResponse from(SubscriptionPlanEntity plan) {
        return new SubscriptionPlanResponse(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getBillingInterval(),
                plan.getPriceAmount(),
                plan.getCurrency()
        );
    }
}
