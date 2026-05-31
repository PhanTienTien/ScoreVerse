package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.BundleItemEntity;
import com.scoreverse.catalog.domain.BundleItemId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BundleItemRepository extends JpaRepository<BundleItemEntity, BundleItemId> {

    List<BundleItemEntity> findByBundleProduct_IdOrderBySortOrderAsc(UUID bundleProductId);
}
