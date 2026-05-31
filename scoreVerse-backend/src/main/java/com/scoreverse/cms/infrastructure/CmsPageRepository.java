package com.scoreverse.cms.infrastructure;

import com.scoreverse.cms.domain.CmsPageEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CmsPageRepository extends JpaRepository<CmsPageEntity, UUID> {

    Optional<CmsPageEntity> findBySlug(String slug);

    Optional<CmsPageEntity> findBySlugAndPublishedTrue(String slug);

    List<CmsPageEntity> findAllByOrderByUpdatedAtDesc();
}
