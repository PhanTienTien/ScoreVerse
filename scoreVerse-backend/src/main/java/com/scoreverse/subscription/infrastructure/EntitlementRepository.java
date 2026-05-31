package com.scoreverse.subscription.infrastructure;

import com.scoreverse.subscription.domain.EntitlementEntity;
import com.scoreverse.subscription.domain.EntitlementPermission;
import com.scoreverse.subscription.domain.EntitlementSourceType;
import com.scoreverse.subscription.domain.ResourceType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntitlementRepository extends JpaRepository<EntitlementEntity, UUID> {

    List<EntitlementEntity> findByUserIdAndRevokedAtIsNull(UUID userId);

    List<EntitlementEntity> findBySourceTypeAndSourceIdAndRevokedAtIsNull(
            EntitlementSourceType sourceType,
            UUID sourceId
    );

    boolean existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
            UUID userId,
            EntitlementPermission permission,
            ResourceType resourceType,
            UUID resourceId);
}
