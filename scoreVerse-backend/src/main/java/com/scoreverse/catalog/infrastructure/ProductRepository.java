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
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {

    Optional<ProductEntity> findBySlug(String slug);

    List<ProductEntity> findByStatusAndVisibility(ProductStatus status, ProductVisibility visibility);

    @Query("SELECT p FROM ProductEntity p WHERE " +
           "(:title IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
           "(:status IS NULL OR p.status = :status) AND " +
           "(:liturgicalPosition IS NULL OR LOWER(p.liturgicalPosition) LIKE LOWER(CONCAT('%', :liturgicalPosition, '%'))) " +
           "ORDER BY p.updatedAt DESC")
    Page<ProductEntity> findByFilters(
            @Param("title") String title,
            @Param("status") ProductStatus status,
            @Param("liturgicalPosition") String liturgicalPosition,
            Pageable pageable);
}
