package com.scoreverse.media.infrastructure;

import com.scoreverse.media.domain.MediaProcessingJobEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaProcessingJobRepository extends JpaRepository<MediaProcessingJobEntity, UUID> {

    void deleteByMediaAssetId(UUID mediaAssetId);
}
