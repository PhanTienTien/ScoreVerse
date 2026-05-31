package com.scoreverse.cms.api.dto;

import com.scoreverse.cms.domain.CmsPageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record CreateCmsPageRequest(
        @NotBlank String slug,
        @NotNull CmsPageType pageType,
        @NotBlank String title,
        String body,
        Map<String, Object> metadata
) {
}
