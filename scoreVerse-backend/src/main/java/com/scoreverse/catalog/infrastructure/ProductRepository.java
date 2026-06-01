package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.ProductEntity;
import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductVisibility;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {

    Optional<ProductEntity> findBySlug(String slug);

    List<ProductEntity> findByStatusAndVisibility(ProductStatus status, ProductVisibility visibility);

    Page<ProductEntity> findAllByOrderByUpdatedAtDesc(Pageable pageable);

    Page<ProductEntity> findByTitleContainingIgnoreCaseOrderByUpdatedAtDesc(String title, Pageable pageable);

    Page<ProductEntity> findByStatusOrderByUpdatedAtDesc(ProductStatus status, Pageable pageable);

    Page<ProductEntity> findByTitleContainingIgnoreCaseAndStatusOrderByUpdatedAtDesc(
            String title, ProductStatus status, Pageable pageable);
}
