package com.scoreverse.cms.api;

import com.scoreverse.cms.api.dto.CmsPageResponse;
import com.scoreverse.cms.application.CmsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cms")
public class PublicCmsController {

    private final CmsService cmsService;

    public PublicCmsController(CmsService cmsService) {
        this.cmsService = cmsService;
    }

    @GetMapping("/pages/{slug}")
    CmsPageResponse getPage(@PathVariable String slug) {
        return cmsService.getPublishedPage(slug);
    }
}
