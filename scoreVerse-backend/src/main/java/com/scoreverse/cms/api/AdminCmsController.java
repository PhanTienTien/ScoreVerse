package com.scoreverse.cms.api;

import com.scoreverse.cms.api.dto.CmsPageResponse;
import com.scoreverse.cms.api.dto.CreateCmsPageRequest;
import com.scoreverse.cms.api.dto.UpdateCmsPageRequest;
import com.scoreverse.cms.application.CmsService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/cms")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCmsController {

    private final CmsService cmsService;

    public AdminCmsController(CmsService cmsService) {
        this.cmsService = cmsService;
    }

    @GetMapping("/pages")
    List<CmsPageResponse> listPages() {
        return cmsService.listAllPages();
    }

    @PostMapping("/pages")
    @ResponseStatus(HttpStatus.CREATED)
    CmsPageResponse createPage(@Valid @RequestBody CreateCmsPageRequest request) {
        return cmsService.createPage(request);
    }

    @PatchMapping("/pages/{id}")
    CmsPageResponse updatePage(@PathVariable UUID id, @RequestBody UpdateCmsPageRequest request) {
        return cmsService.updatePage(id, request);
    }

    @DeleteMapping("/pages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deletePage(@PathVariable UUID id) {
        cmsService.deletePage(id);
    }
}
