package com.scoreverse.catalog.api.dto;

import com.scoreverse.catalog.domain.ProductVisibility;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateProductRequest(
        @Size(max = 500) String title,
        String description,
        @Size(max = 255) String slug,
        Boolean previewEnabled,
        ProductVisibility visibility,
        List<@Size(max = 128) String> tags,
        @Size(max = 255) String liturgicalPosition
) {
}
