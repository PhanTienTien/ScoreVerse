package com.scoreverse.catalog.api;

import com.scoreverse.catalog.api.dto.CreateProductRequest;
import com.scoreverse.catalog.api.dto.CreateVariantRequest;
import com.scoreverse.catalog.api.dto.ProductDetailResponse;
import com.scoreverse.catalog.api.dto.ProductSummaryResponse;
import com.scoreverse.catalog.api.dto.UpdateProductRequest;
import com.scoreverse.catalog.api.dto.VariantResponse;
import com.scoreverse.catalog.application.CatalogService;
import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.common.web.PageResponse;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/products")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

    private final CatalogService catalogService;

    public AdminProductController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    PageResponse<ProductSummaryResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) String liturgicalPosition
    ) {
        return catalogService.listAllProductsForAdmin(page, size, q, status, liturgicalPosition);
    }

    @GetMapping("/{id}")
    ProductDetailResponse get(@PathVariable UUID id) {
        return catalogService.getAdminProduct(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ProductDetailResponse create(@Valid @RequestBody CreateProductRequest request) {
        return catalogService.createProduct(request);
    }

    @PatchMapping("/{id}")
    ProductDetailResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
        return catalogService.updateProduct(id, request);
    }

    @PostMapping("/{id}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    VariantResponse addVariant(@PathVariable UUID id, @Valid @RequestBody CreateVariantRequest request) {
        return catalogService.addVariant(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteProduct(@PathVariable UUID id) {
        catalogService.deleteProduct(id);
    }

    @DeleteMapping("/{id}/variants/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteVariant(@PathVariable UUID id, @PathVariable UUID variantId) {
        catalogService.deleteVariant(variantId);
    }

    @PostMapping("/{id}/publish")
    ProductDetailResponse publish(@PathVariable UUID id) {
        return catalogService.publishProduct(id);
    }

    @PostMapping("/{id}/unpublish")
    ProductDetailResponse unpublish(@PathVariable UUID id) {
        return catalogService.unpublishProduct(id);
    }
}
