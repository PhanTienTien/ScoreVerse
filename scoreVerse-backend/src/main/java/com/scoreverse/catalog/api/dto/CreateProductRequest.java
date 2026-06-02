package com.scoreverse.catalog.api.dto;

import com.scoreverse.catalog.domain.ProductType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateProductRequest(
        @NotBlank @Size(max = 500) String title,
        String description,
        @NotNull ProductType productType,
        @Size(max = 255) String slug,
        Boolean previewEnabled,
        List<@NotBlank @Size(max = 128) String> tags,
        @Size(max = 255) String liturgicalPosition
) {
}
