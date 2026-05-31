package com.scoreverse.cms.api.dto;

import com.scoreverse.cms.domain.CmsPageType;
import java.util.Map;

public record UpdateCmsPageRequest(
        String slug,
        CmsPageType pageType,
        String title,
        String body,
        Map<String, Object> metadata,
        Boolean published
) {
}
