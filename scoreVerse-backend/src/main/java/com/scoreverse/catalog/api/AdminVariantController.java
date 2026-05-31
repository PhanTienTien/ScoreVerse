package com.scoreverse.catalog.api;

import com.scoreverse.catalog.api.dto.CreateMediaAssetRequest;
import com.scoreverse.catalog.api.dto.MediaAssetResponse;
import com.scoreverse.catalog.api.dto.UpdateVariantRequest;
import com.scoreverse.catalog.api.dto.VariantResponse;
import com.scoreverse.catalog.application.CatalogService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVariantController {

    private final CatalogService catalogService;

    public AdminVariantController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @PatchMapping("/variants/{id}")
    VariantResponse updateVariant(@PathVariable UUID id, @Valid @RequestBody UpdateVariantRequest request) {
        return catalogService.updateVariant(id, request);
    }

    @PostMapping("/variants/{id}/media")
    @ResponseStatus(HttpStatus.CREATED)
    MediaAssetResponse registerMedia(
            @PathVariable UUID id,
            @Valid @RequestBody CreateMediaAssetRequest request
    ) {
        return catalogService.registerMediaAsset(id, request);
    }
}
