package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProcessingStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MediaAssetRepository extends JpaRepository<MediaAssetEntity, UUID> {

    List<MediaAssetEntity> findByProductId(UUID productId);

    List<MediaAssetEntity> findByProductIdAndVariantIdIsNull(UUID productId);

    List<MediaAssetEntity> findByProductIdAndVariantId(UUID productId, UUID variantId);

    List<MediaAssetEntity> findByProductIdAndVariantIdAndMediaType(
            UUID productId, UUID variantId, MediaType mediaType);

    Optional<MediaAssetEntity> findFirstByVariantIdAndMediaTypeAndProcessingStatus(
            UUID variantId, MediaType mediaType, ProcessingStatus processingStatus);

    @Query("""
            SELECT a FROM MediaAssetEntity a
            WHERE a.product.id = :productId
              AND a.mediaType = :type
              AND a.processingStatus = :status
              AND a.publicUrl IS NOT NULL
            ORDER BY a.createdAt ASC
            """)
    List<MediaAssetEntity> findReadyPublicAssets(
            @Param("productId") UUID productId,
            @Param("type") MediaType type,
            @Param("status") ProcessingStatus status,
            Pageable pageable);

    @Query(value = "SELECT * FROM media_assets WHERE media_type = 'PDF_PREVIEW_PAGE' AND preview_config->>'sourceAssetId' = :sourceAssetId",
           nativeQuery = true)
    List<MediaAssetEntity> findPdfPreviewPagesBySourceAssetId(@Param("sourceAssetId") String sourceAssetId);
}
