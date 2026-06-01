package com.scoreverse.cms.application;

import com.scoreverse.cms.api.dto.CmsPageResponse;
import com.scoreverse.cms.api.dto.CreateCmsPageRequest;
import com.scoreverse.cms.api.dto.UpdateCmsPageRequest;
import com.scoreverse.cms.domain.CmsPageEntity;
import com.scoreverse.cms.infrastructure.CmsPageRepository;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CmsService {

    private final CmsPageRepository cmsPageRepository;

    public CmsService(CmsPageRepository cmsPageRepository) {
        this.cmsPageRepository = cmsPageRepository;
    }

    @Transactional(readOnly = true)
    public CmsPageResponse getPublishedPage(String slug) {
        return cmsPageRepository.findBySlugAndPublishedTrue(slug)
                .map(CmsPageResponse::from)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "Page not found: " + slug));
    }

    @Transactional(readOnly = true)
    public List<CmsPageResponse> listAllPages() {
        return cmsPageRepository.findAllByOrderByUpdatedAtDesc()
                .stream()
                .map(CmsPageResponse::from)
                .toList();
    }

    @Transactional
    public CmsPageResponse createPage(CreateCmsPageRequest request) {
        cmsPageRepository.findBySlug(request.slug()).ifPresent(existing -> {
            throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT, "Slug already exists: " + request.slug());
        });

        Instant now = Instant.now();
        CmsPageEntity page = new CmsPageEntity();
        page.setId(UUID.randomUUID());
        page.setSlug(request.slug());
        page.setPageType(request.pageType());
        page.setTitle(request.title());
        page.setBody(request.body());
        page.setMetadata(request.metadata());
        page.setPublished(false);
        page.setUpdatedAt(now);
        cmsPageRepository.save(page);
        return CmsPageResponse.from(page);
    }

    @Transactional
    public void deletePage(UUID id) {
        CmsPageEntity page = cmsPageRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "Page not found"));
        cmsPageRepository.delete(page);
    }

    @Transactional
    public CmsPageResponse updatePage(UUID id, UpdateCmsPageRequest request) {
        CmsPageEntity page = cmsPageRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "Page not found"));

        if (request.slug() != null && !request.slug().equals(page.getSlug())) {
            cmsPageRepository.findBySlug(request.slug()).ifPresent(existing -> {
                throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT, "Slug already exists: " + request.slug());
            });
            page.setSlug(request.slug());
        }

        Instant now = Instant.now();
        if (request.pageType() != null) page.setPageType(request.pageType());
        if (request.title() != null) page.setTitle(request.title());
        if (request.body() != null) page.setBody(request.body());
        if (request.metadata() != null) page.setMetadata(request.metadata());
        if (request.published() != null) {
            page.setPublished(request.published());
            if (request.published() && page.getPublishedAt() == null) {
                page.setPublishedAt(now);
            }
        }
        page.setUpdatedAt(now);
        cmsPageRepository.save(page);
        return CmsPageResponse.from(page);
    }
}
