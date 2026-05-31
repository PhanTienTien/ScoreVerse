package com.scoreverse.commerce.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AddCartItemRequest(
        @NotNull UUID variantId,
        @Min(1) int quantity
) {
    public AddCartItemRequest {
        if (quantity < 1) {
            quantity = 1;
        }
    }
}
