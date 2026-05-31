package com.scoreverse.catalog.infrastructure;

import com.scoreverse.catalog.domain.TagEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<TagEntity, UUID> {

    Optional<TagEntity> findByNameIgnoreCase(String name);
}
