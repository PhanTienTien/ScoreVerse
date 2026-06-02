package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.ProductEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public class ProductSearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public Page<ProductEntity> searchPublished(
            String q,
            String instrument,
            String genre,
            String difficulty,
            String key,
            String tag,
            String liturgicalPosition,
            Pageable pageable
    ) {
        StringBuilder where = new StringBuilder("""
                WHERE p.status = 'PUBLISHED'
                  AND p.visibility = 'PUBLIC'
                """);
        Map<String, Object> params = new HashMap<>();

        if (instrument != null && !instrument.isBlank()) {
            where.append(" AND v.instrument = :instrument");
            params.put("instrument", instrument);
        }
        if (genre != null && !genre.isBlank()) {
            where.append(" AND v.genre = :genre");
            params.put("genre", genre);
        }
        if (difficulty != null && !difficulty.isBlank()) {
            where.append(" AND v.difficulty = :difficulty");
            params.put("difficulty", difficulty);
        }
        if (key != null && !key.isBlank()) {
            where.append(" AND v.musical_key = :key");
            params.put("key", key);
        }
        if (tag != null && !tag.isBlank()) {
            where.append("""
                     AND EXISTS (
                       SELECT 1 FROM product_tags pt
                       JOIN tags t ON t.id = pt.tag_id
                       WHERE pt.product_id = p.id AND LOWER(t.name) = LOWER(:tag)
                     )
                    """);
            params.put("tag", tag.trim());
        }
        if (liturgicalPosition != null && !liturgicalPosition.isBlank()) {
            if ("Khác".equalsIgnoreCase(liturgicalPosition.trim())) {
                where.append("""
                         AND p.liturgical_position IS NOT NULL
                         AND p.liturgical_position <> ''
                         AND p.liturgical_position NOT ILIKE '%Nhập lễ%'
                         AND p.liturgical_position NOT ILIKE '%Dâng lễ%'
                         AND p.liturgical_position NOT ILIKE '%Hiệp lễ%'
                         AND p.liturgical_position NOT ILIKE '%Kết lễ%'
                        """);
            } else {
                where.append(" AND p.liturgical_position ILIKE :liturgicalPosition");
                params.put("liturgicalPosition", "%" + liturgicalPosition.trim() + "%");
            }
        }
        if (q != null && !q.isBlank()) {
            where.append(" AND p.search_vector @@ plainto_tsquery('simple', :q)");
            params.put("q", q.trim());
        }

        String baseFrom = """
                FROM products p
                INNER JOIN product_variants v ON v.product_id = p.id
                """;

        String countSql = "SELECT COUNT(DISTINCT p.id) " + baseFrom + where;
        Query countQuery = entityManager.createNativeQuery(countSql);
        params.forEach(countQuery::setParameter);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        String selectSql = """
                SELECT DISTINCT p.*
                """ + baseFrom + where + """
                 ORDER BY p.created_at DESC
                """;

        Query selectQuery = entityManager.createNativeQuery(selectSql, ProductEntity.class);
        params.forEach(selectQuery::setParameter);
        selectQuery.setFirstResult((int) pageable.getOffset());
        selectQuery.setMaxResults(pageable.getPageSize());

        @SuppressWarnings("unchecked")
        List<ProductEntity> content = selectQuery.getResultList();
        return new PageImpl<>(content, pageable, total);
    }

    public Page<ProductEntity> searchAdmin(
            String title,
            String status,
            String liturgicalPosition,
            Pageable pageable
    ) {
        StringBuilder where = new StringBuilder("WHERE 1=1");
        Map<String, Object> params = new HashMap<>();

        if (title != null && !title.isBlank()) {
            where.append(" AND LOWER(p.title) LIKE :title");
            params.put("title", "%" + title.trim().toLowerCase() + "%");
        }
        if (status != null && !status.isBlank()) {
            where.append(" AND p.status = :status");
            params.put("status", status.trim());
        }
        if (liturgicalPosition != null && !liturgicalPosition.isBlank()) {
            if ("Khác".equalsIgnoreCase(liturgicalPosition.trim())) {
                where.append("""
                         AND p.liturgical_position IS NOT NULL
                         AND p.liturgical_position <> ''
                         AND p.liturgical_position NOT ILIKE '%Nhập lễ%'
                         AND p.liturgical_position NOT ILIKE '%Dâng lễ%'
                         AND p.liturgical_position NOT ILIKE '%Hiệp lễ%'
                         AND p.liturgical_position NOT ILIKE '%Kết lễ%'
                        """);
            } else {
                where.append(" AND p.liturgical_position ILIKE :liturgicalPosition");
                params.put("liturgicalPosition", "%" + liturgicalPosition.trim() + "%");
            }
        }

        String countSql = "SELECT COUNT(*) FROM products p " + where;
        Query countQuery = entityManager.createNativeQuery(countSql);
        params.forEach(countQuery::setParameter);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        String selectSql = "SELECT p.* FROM products p " + where + " ORDER BY p.updated_at DESC";
        Query selectQuery = entityManager.createNativeQuery(selectSql, ProductEntity.class);
        params.forEach(selectQuery::setParameter);
        selectQuery.setFirstResult((int) pageable.getOffset());
        selectQuery.setMaxResults(pageable.getPageSize());

        @SuppressWarnings("unchecked")
        List<ProductEntity> content = selectQuery.getResultList();
        return new PageImpl<>(content, pageable, total);
    }

    @SuppressWarnings("unchecked")
    public List<String> getStorageKeysForProduct(java.util.UUID productId) {
        return entityManager.createNativeQuery(
                "SELECT storage_key FROM media_assets WHERE product_id = :productId")
                .setParameter("productId", productId)
                .getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<String> getStorageKeysForVariant(java.util.UUID variantId) {
        return entityManager.createNativeQuery(
                "SELECT storage_key FROM media_assets WHERE variant_id = :variantId")
                .setParameter("variantId", variantId)
                .getResultList();
    }

    public boolean productHasOrderItems(java.util.UUID productId) {
        Number count = (Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM order_items oi " +
                "INNER JOIN product_variants pv ON pv.id = oi.variant_id " +
                "WHERE pv.product_id = :productId")
                .setParameter("productId", productId)
                .getSingleResult();
        return count.longValue() > 0;
    }

    public boolean variantHasOrderItems(java.util.UUID variantId) {
        Number count = (Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM order_items WHERE variant_id = :variantId")
                .setParameter("variantId", variantId)
                .getSingleResult();
        return count.longValue() > 0;
    }

    public void recordView(java.util.UUID productId) {
        entityManager.createNativeQuery(
                "INSERT INTO product_view_events(id, product_id, viewed_at) " +
                "VALUES (gen_random_uuid(), :productId, NOW())")
                .setParameter("productId", productId)
                .executeUpdate();
    }

    public void refreshSearchVector(java.util.UUID productId) {
        entityManager.createNativeQuery("""
                        UPDATE products p
                        SET search_vector = to_tsvector('simple',
                            coalesce(p.title, '') || ' ' ||
                            coalesce(p.description, '') || ' ' ||
                            coalesce((
                                SELECT string_agg(t.name, ' ')
                                FROM product_tags pt
                                JOIN tags t ON t.id = pt.tag_id
                                WHERE pt.product_id = p.id
                            ), ''))
                        WHERE p.id = :id
                        """)
                .setParameter("id", productId)
                .executeUpdate();
    }
}
