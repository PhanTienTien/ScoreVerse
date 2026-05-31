package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.ProductVariantEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductVariantRepository extends JpaRepository<ProductVariantEntity, UUID> {

    Optional<ProductVariantEntity> findBySku(String sku);

    List<ProductVariantEntity> findByProductIdOrderBySortOrderAsc(UUID productId);
}
