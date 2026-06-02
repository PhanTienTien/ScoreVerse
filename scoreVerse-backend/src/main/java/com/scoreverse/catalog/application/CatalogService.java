package com.scoreverse.catalog.application;

import com.scoreverse.catalog.api.dto.CreateMediaAssetRequest;
import com.scoreverse.catalog.api.dto.CreateProductRequest;
import com.scoreverse.catalog.api.dto.CreateVariantRequest;
import com.scoreverse.catalog.api.dto.MediaAssetResponse;
import com.scoreverse.catalog.api.dto.ProductDetailResponse;
import com.scoreverse.catalog.api.dto.ProductSummaryResponse;
import com.scoreverse.catalog.api.dto.UpdateProductRequest;
import com.scoreverse.catalog.api.dto.UpdateVariantRequest;
import com.scoreverse.catalog.api.dto.VariantResponse;
import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import com.scoreverse.catalog.domain.ProductEntity;
import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductTagEntity;
import com.scoreverse.catalog.domain.ProductTagId;
import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.catalog.domain.ProductVisibility;
import com.scoreverse.catalog.domain.TagEntity;
import com.scoreverse.catalog.infrastructure.MediaAssetRepository;
import com.scoreverse.catalog.infrastructure.ProductRepository;
import com.scoreverse.catalog.infrastructure.ProductSearchRepository;
import com.scoreverse.catalog.infrastructure.ProductTagRepository;
import com.scoreverse.catalog.infrastructure.ProductVariantRepository;
import com.scoreverse.catalog.infrastructure.TagRepository;
import com.scoreverse.media.storage.ObjectStorage;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.common.web.PageResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final TagRepository tagRepository;
    private final ProductTagRepository productTagRepository;
    private final ProductSearchRepository productSearchRepository;
    private final ObjectStorage objectStorage;

    public CatalogService(
            ProductRepository productRepository,
            ProductVariantRepository variantRepository,
            MediaAssetRepository mediaAssetRepository,
            TagRepository tagRepository,
            ProductTagRepository productTagRepository,
            ProductSearchRepository productSearchRepository,
            ObjectStorage objectStorage
    ) {
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.tagRepository = tagRepository;
        this.productTagRepository = productTagRepository;
        this.productSearchRepository = productSearchRepository;
        this.objectStorage = objectStorage;
    }

    @Transactional
    public ProductDetailResponse createProduct(CreateProductRequest request) {
        Instant now = Instant.now();
        String slug = resolveUniqueSlug(request.slug(), request.title());

        ProductEntity product = new ProductEntity();
        product.setId(UUID.randomUUID());
        product.setSlug(slug);
        product.setTitle(request.title().trim());
        product.setDescription(request.description());
        product.setProductType(request.productType());
        product.setStatus(ProductStatus.DRAFT);
        product.setVisibility(ProductVisibility.PUBLIC);
        product.setPreviewEnabled(request.previewEnabled() == null || request.previewEnabled());
        product.setLiturgicalPosition(request.liturgicalPosition());
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        productRepository.save(product);
        syncTags(product, request.tags());
        productSearchRepository.refreshSearchVector(product.getId());
        return toAdminDetail(product);
    }

    @Transactional
    public ProductDetailResponse updateProduct(UUID productId, UpdateProductRequest request) {
        ProductEntity product = requireProduct(productId);
        if (request.title() != null) {
            product.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            product.setDescription(request.description());
        }
        if (request.slug() != null) {
            product.setSlug(resolveUniqueSlugForUpdate(productId, request.slug()));
        }
        if (request.previewEnabled() != null) {
            product.setPreviewEnabled(request.previewEnabled());
        }
        if (request.visibility() != null) {
            product.setVisibility(request.visibility());
        }
        if (request.liturgicalPosition() != null) {
            product.setLiturgicalPosition(request.liturgicalPosition().isBlank() ? null : request.liturgicalPosition().trim());
        }
        product.setUpdatedAt(Instant.now());
        productRepository.save(product);
        if (request.tags() != null) {
            productTagRepository.deleteByIdProductId(productId);
            syncTags(product, request.tags());
        }
        productSearchRepository.refreshSearchVector(product.getId());
        return toAdminDetail(product);
    }

    @Transactional
    public ProductDetailResponse publishProduct(UUID productId) {
        ProductEntity product = requireProduct(productId);
        List<ProductVariantEntity> variants = variantRepository.findByProductIdOrderBySortOrderAsc(productId);
        if (variants.isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST, "Product must have at least one variant");
        }
        product.setStatus(ProductStatus.PUBLISHED);
        product.setUpdatedAt(Instant.now());
        productRepository.save(product);
        return toAdminDetail(product);
    }

    @Transactional
    public ProductDetailResponse unpublishProduct(UUID productId) {
        ProductEntity product = requireProduct(productId);
        product.setStatus(ProductStatus.DRAFT);
        product.setUpdatedAt(Instant.now());
        productRepository.save(product);
        return toAdminDetail(product);
    }

    @Transactional
    public VariantResponse addVariant(UUID productId, CreateVariantRequest request) {
        ProductEntity product = requireProduct(productId);
        if (variantRepository.findBySku(request.sku()).isPresent()) {
            throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT, "SKU already exists");
        }
        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setId(UUID.randomUUID());
        variant.setProduct(product);
        variant.setSku(request.sku().trim());
        variant.setTitle(request.title().trim());
        variant.setPriceAmount(request.priceAmount());
        variant.setCurrency("VND");
        variant.setInstrument(request.instrument());
        variant.setGenre(request.genre());
        variant.setDifficulty(request.difficulty());
        variant.setMusicalKey(request.musicalKey());
        variant.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 0);
        variant.setCreatedAt(Instant.now());
        variantRepository.save(variant);
        product.setUpdatedAt(Instant.now());
        productRepository.save(product);
        return VariantResponse.from(variant, List.of(), true);
    }

    @Transactional
    public VariantResponse updateVariant(UUID variantId, UpdateVariantRequest request) {
        ProductVariantEntity variant = requireVariant(variantId);
        if (request.title() != null) {
            variant.setTitle(request.title().trim());
        }
        if (request.priceAmount() != null) {
            variant.setPriceAmount(request.priceAmount());
        }
        if (request.instrument() != null) {
            variant.setInstrument(request.instrument());
        }
        if (request.genre() != null) {
            variant.setGenre(request.genre());
        }
        if (request.difficulty() != null) {
            variant.setDifficulty(request.difficulty());
        }
        if (request.musicalKey() != null) {
            variant.setMusicalKey(request.musicalKey());
        }
        if (request.sortOrder() != null) {
            variant.setSortOrder(request.sortOrder());
        }
        variantRepository.save(variant);
        variant.getProduct().setUpdatedAt(Instant.now());
        productRepository.save(variant.getProduct());
        return VariantResponse.from(variant, loadAssetsForVariant(variant), true);
    }

    @Transactional
    public MediaAssetResponse registerMediaAsset(UUID variantId, CreateMediaAssetRequest request) {
        ProductVariantEntity variant = requireVariant(variantId);
        MediaAssetEntity asset = new MediaAssetEntity();
        asset.setId(UUID.randomUUID());
        asset.setProduct(variant.getProduct());
        asset.setVariant(variant);
        asset.setMediaType(request.mediaType());
        asset.setStorageKey(request.storageKey().trim());
        asset.setPublicUrl(request.publicUrl());
        asset.setDurationSeconds(request.durationSeconds());
        asset.setPreviewConfig(request.previewConfig());
        asset.setProcessingStatus(resolveInitialProcessingStatus(request.mediaType()));
        asset.setCreatedAt(Instant.now());
        mediaAssetRepository.save(asset);
        return MediaAssetResponse.from(asset);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> listPublishedProducts(
            String q,
            String instrument,
            String genre,
            String difficulty,
            String key,
            String tag,
            String liturgicalPosition,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        Page<ProductEntity> result = productSearchRepository.searchPublished(
                q, instrument, genre, difficulty, key, tag, liturgicalPosition, pageable
        );
        List<ProductSummaryResponse> items = result.getContent().stream()
                .map(this::toSummary)
                .toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getPublishedProductBySlug(String slug) {
        ProductEntity product = productRepository.findBySlug(slug)
                .filter(p -> p.getStatus() == ProductStatus.PUBLISHED && p.getVisibility() == ProductVisibility.PUBLIC)
                .orElseThrow(() -> notFound("Product not found"));
        return toPublicDetail(product);
    }

    @Transactional(readOnly = true)
    public VariantResponse getPublishedVariant(String slug, String sku) {
        ProductEntity product = productRepository.findBySlug(slug)
                .filter(p -> p.getStatus() == ProductStatus.PUBLISHED && p.getVisibility() == ProductVisibility.PUBLIC)
                .orElseThrow(() -> notFound("Product not found"));
        ProductVariantEntity variant = variantRepository.findBySku(sku)
                .filter(v -> v.getProduct().getId().equals(product.getId()))
                .orElseThrow(() -> notFound("Variant not found"));
        return VariantResponse.from(variant, loadAssetsForVariant(variant), false);
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getAdminProduct(UUID productId) {
        return toAdminDetail(requireProduct(productId));
    }

    private ProductDetailResponse toAdminDetail(ProductEntity product) {
        List<String> tags = loadTagNames(product.getId());
        List<VariantResponse> variants = loadVariants(product.getId(), true);
        return ProductDetailResponse.from(product, tags, variants, true);
    }

    private ProductDetailResponse toPublicDetail(ProductEntity product) {
        List<String> tags = loadTagNames(product.getId());
        List<VariantResponse> variants = loadVariants(product.getId(), false);
        return ProductDetailResponse.from(product, tags, variants, false);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> listAllProductsForAdmin(
            int page, int size, String q, ProductStatus status, String liturgicalPosition) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        String titleFilter = (q != null && !q.isBlank()) ? q.trim() : null;
        String statusFilter = (status != null) ? status.name() : null;
        String liturgicalFilter = (liturgicalPosition != null && !liturgicalPosition.isBlank()) ? liturgicalPosition.trim() : null;

        Page<ProductEntity> result = productSearchRepository.searchAdmin(titleFilter, statusFilter, liturgicalFilter, pageable);

        List<ProductSummaryResponse> items = result.getContent().stream()
                .map(this::toAdminSummary)
                .toList();
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private ProductSummaryResponse toSummary(ProductEntity product) {
        List<ProductVariantEntity> variants = variantRepository.findByProductIdOrderBySortOrderAsc(product.getId());
        Long minPrice = variants.stream().map(ProductVariantEntity::getPriceAmount).min(Comparator.naturalOrder()).orElse(null);
        UUID firstVariantId = variants.isEmpty() ? null : variants.get(0).getId();
        return new ProductSummaryResponse(
                product.getId(), product.getSlug(), product.getTitle(), product.getDescription(),
                product.getProductType(), product.isPreviewEnabled(), product.getLiturgicalPosition(),
                loadTagNames(product.getId()),
                minPrice, variants.isEmpty() ? null : "VND",
                resolveThumbnailUrl(product.getId()), firstVariantId,
                null, null, null
        );
    }

    private ProductSummaryResponse toAdminSummary(ProductEntity product) {
        List<ProductVariantEntity> variants = variantRepository.findByProductIdOrderBySortOrderAsc(product.getId());
        Long minPrice = variants.stream().map(ProductVariantEntity::getPriceAmount).min(Comparator.naturalOrder()).orElse(null);
        UUID firstVariantId = variants.isEmpty() ? null : variants.get(0).getId();
        return new ProductSummaryResponse(
                product.getId(), product.getSlug(), product.getTitle(), product.getDescription(),
                product.getProductType(), product.isPreviewEnabled(), product.getLiturgicalPosition(),
                loadTagNames(product.getId()),
                minPrice, variants.isEmpty() ? null : "VND",
                resolveThumbnailUrl(product.getId()), firstVariantId,
                product.getStatus(), product.getVisibility(), product.getUpdatedAt()
        );
    }

    private String resolveThumbnailUrl(UUID productId) {
        Pageable first = PageRequest.of(0, 1);
        return mediaAssetRepository
                .findReadyPublicAssets(productId, MediaType.THUMBNAIL, ProcessingStatus.READY, first)
                .stream().findFirst()
                .or(() -> mediaAssetRepository
                        .findReadyPublicAssets(productId, MediaType.PDF_PREVIEW_PAGE, ProcessingStatus.READY, first)
                        .stream().findFirst())
                .map(MediaAssetEntity::getPublicUrl)
                .orElse(null);
    }

    private List<VariantResponse> loadVariants(UUID productId, boolean isAdmin) {
        return variantRepository.findByProductIdOrderBySortOrderAsc(productId).stream()
                .map(v -> VariantResponse.from(v, loadAssetsForVariant(v), isAdmin))
                .toList();
    }

    private List<MediaAssetEntity> loadAssetsForVariant(ProductVariantEntity variant) {
        List<MediaAssetEntity> variantAssets = mediaAssetRepository.findByProductIdAndVariantId(
                variant.getProduct().getId(), variant.getId());
        List<MediaAssetEntity> productAssets = mediaAssetRepository.findByProductIdAndVariantIdIsNull(
                variant.getProduct().getId());
        List<MediaAssetEntity> combined = new ArrayList<>(productAssets);
        combined.addAll(variantAssets);
        return combined;
    }

    private List<String> loadTagNames(UUID productId) {
        return productTagRepository.findByIdProductId(productId).stream()
                .map(pt -> pt.getTag().getName())
                .sorted()
                .toList();
    }

    private void syncTags(ProductEntity product, List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return;
        }
        for (String rawName : tagNames) {
            String name = rawName.trim();
            if (name.isBlank()) {
                continue;
            }
            TagEntity tag = tagRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> {
                        TagEntity created = new TagEntity();
                        created.setId(UUID.randomUUID());
                        created.setName(name);
                        return tagRepository.save(created);
                    });
            ProductTagEntity link = new ProductTagEntity();
            link.setId(new ProductTagId(product.getId(), tag.getId()));
            link.setProduct(product);
            link.setTag(tag);
            productTagRepository.save(link);
        }
    }

    private String resolveUniqueSlug(String requestedSlug, String title) {
        String base = requestedSlug != null && !requestedSlug.isBlank()
                ? SlugGenerator.fromTitle(requestedSlug)
                : SlugGenerator.fromTitle(title);
        return ensureUniqueSlug(base, null);
    }

    private String resolveUniqueSlugForUpdate(UUID productId, String requestedSlug) {
        String base = SlugGenerator.fromTitle(requestedSlug);
        return ensureUniqueSlug(base, productId);
    }

    private String ensureUniqueSlug(String baseSlug, UUID excludeProductId) {
        String candidate = baseSlug;
        int attempt = 0;
        while (true) {
            var existing = productRepository.findBySlug(candidate);
            if (existing.isEmpty() || (excludeProductId != null && existing.get().getId().equals(excludeProductId))) {
                return candidate;
            }
            attempt++;
            candidate = SlugGenerator.ensureUnique(baseSlug, attempt);
        }
    }

    private ProcessingStatus resolveInitialProcessingStatus(MediaType type) {
        if (type == MediaType.PDF_ORIGINAL) {
            return ProcessingStatus.PENDING;
        }
        return ProcessingStatus.READY;
    }

    @Transactional
    public void deleteProduct(UUID productId) {
        if (productSearchRepository.productHasOrderItems(productId)) {
            throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT,
                    "Không thể xóa sản phẩm này vì đã có trong đơn hàng. Hãy lưu trữ (archive) thay vì xóa.");
        }
        // Collect storage keys via native query — do NOT load MediaAssetEntity into
        // the session, otherwise Hibernate 6 throws TransientObjectException on
        // commit when it finds MediaAssetEntity (persistent) referencing the just-
        // removed ProductEntity.
        List<String> storageKeys = productSearchRepository.getStorageKeysForProduct(productId);
        productRepository.deleteById(productId);
        storageKeys.forEach(key -> { try { objectStorage.delete(key); } catch (Exception ignored) {} });
    }

    @Transactional
    public void deleteVariant(UUID variantId) {
        if (productSearchRepository.variantHasOrderItems(variantId)) {
            throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT,
                    "Không thể xóa variant này vì đã có trong đơn hàng. Hãy tạo variant mới thay thế.");
        }
        List<String> storageKeys = productSearchRepository.getStorageKeysForVariant(variantId);
        variantRepository.deleteById(variantId);
        storageKeys.forEach(key -> { try { objectStorage.delete(key); } catch (Exception ignored) {} });
    }

    @Transactional
    public void recordProductView(String slug) {
        productRepository.findBySlug(slug)
                .filter(p -> p.getStatus() == ProductStatus.PUBLISHED)
                .ifPresent(p -> productSearchRepository.recordView(p.getId()));
    }

    private ProductEntity requireProduct(UUID id) {
        return productRepository.findById(id).orElseThrow(() -> notFound("Product not found"));
    }

    private ProductVariantEntity requireVariant(UUID id) {
        return variantRepository.findById(id).orElseThrow(() -> notFound("Variant not found"));
    }

    private static ApiException notFound(String message) {
        return new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, message);
    }
}
