package com.scoreverse.commerce.api.dto;

import java.util.List;

public record CartResponse(
        List<CartLineResponse> lines,
        long subtotal,
        String currency
) {
}
