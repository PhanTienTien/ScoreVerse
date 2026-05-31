package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAssetEntity, UUID> {

    List<MediaAssetEntity> findByProductIdAndVariantIdIsNull(UUID productId);

    List<MediaAssetEntity> findByProductIdAndVariantId(UUID productId, UUID variantId);

    List<MediaAssetEntity> findByProductIdAndVariantIdAndMediaType(
            UUID productId, UUID variantId, MediaType mediaType);
}
