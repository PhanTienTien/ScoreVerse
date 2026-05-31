package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.ProductTagEntity;
import com.scoreverse.catalog.domain.ProductTagId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductTagRepository extends JpaRepository<ProductTagEntity, ProductTagId> {

    @Query("SELECT pt FROM ProductTagEntity pt JOIN FETCH pt.tag WHERE pt.id.productId = :productId")
    List<ProductTagEntity> findByIdProductId(@Param("productId") UUID productId);

    void deleteByIdProductId(UUID productId);
}
