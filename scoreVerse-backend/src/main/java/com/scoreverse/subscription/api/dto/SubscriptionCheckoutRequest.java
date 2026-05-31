package com.scoreverse.subscription.api.dto;

import jakarta.validation.constraints.NotBlank;

public record SubscriptionCheckoutRequest(@NotBlank String planCode) {
}
