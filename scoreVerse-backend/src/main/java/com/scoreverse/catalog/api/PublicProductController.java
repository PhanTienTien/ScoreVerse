package com.scoreverse.catalog.api;

import com.scoreverse.catalog.api.dto.VariantResponse;
import com.scoreverse.catalog.application.CatalogService;
import com.scoreverse.catalog.api.dto.ProductDetailResponse;
import com.scoreverse.catalog.api.dto.ProductSummaryResponse;
import com.scoreverse.common.web.PageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class PublicProductController {

    private final CatalogService catalogService;

    public PublicProductController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    PageResponse<ProductSummaryResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String instrument,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String key,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String liturgicalPosition,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return catalogService.listPublishedProducts(q, instrument, genre, difficulty, key, tag, liturgicalPosition, page, size);
    }

    @GetMapping("/{slug}")
    ProductDetailResponse getBySlug(@PathVariable String slug) {
        return catalogService.getPublishedProductBySlug(slug);
    }

    @GetMapping("/{slug}/variants/{sku}")
    VariantResponse getVariant(@PathVariable String slug, @PathVariable String sku) {
        return catalogService.getPublishedVariant(slug, sku);
    }

    @PostMapping("/{slug}/view")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recordView(@PathVariable String slug) {
        catalogService.recordProductView(slug);
    }
}
