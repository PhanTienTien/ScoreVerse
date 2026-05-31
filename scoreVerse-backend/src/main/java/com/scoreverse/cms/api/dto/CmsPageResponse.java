package com.scoreverse.cms.api.dto;

import com.scoreverse.cms.domain.CmsPageEntity;
import com.scoreverse.cms.domain.CmsPageType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record CmsPageResponse(
        UUID id,
        String slug,
        CmsPageType pageType,
        String title,
        String body,
        Map<String, Object> metadata,
        boolean published,
        Instant publishedAt,
        Instant updatedAt
) {
    public static CmsPageResponse from(CmsPageEntity page) {
        return new CmsPageResponse(
                page.getId(),
                page.getSlug(),
                page.getPageType(),
                page.getTitle(),
                page.getBody(),
                page.getMetadata(),
                page.isPublished(),
                page.getPublishedAt(),
                page.getUpdatedAt()
        );
    }
}
