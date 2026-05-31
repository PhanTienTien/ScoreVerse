package com.scoreverse.catalog.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateVariantRequest(
        @Size(max = 500) String title,
        @Min(0) Long priceAmount,
        @Size(max = 128) String instrument,
        @Size(max = 128) String genre,
        @Size(max = 64) String difficulty,
        @Size(max = 32) String musicalKey,
        Integer sortOrder
) {
}
