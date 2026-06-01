package com.scoreverse.subscription.infrastructure;

import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SubscriptionRepository extends JpaRepository<SubscriptionEntity, UUID> {

    @Query("""
            SELECT s FROM SubscriptionEntity s
            WHERE s.user.id = :userId
              AND s.status IN :activeStatuses
              AND s.currentPeriodEnd > :now
            """)
    Optional<SubscriptionEntity> findEffectiveSubscription(
            @Param("userId") UUID userId,
            @Param("now") Instant now,
            @Param("activeStatuses") Collection<SubscriptionStatus> activeStatuses
    );

    @Query("""
            SELECT s FROM SubscriptionEntity s
            WHERE s.status IN :statuses
              AND s.currentPeriodEnd IS NOT NULL
              AND s.currentPeriodEnd < :now
            """)
    List<SubscriptionEntity> findExpiredSubscriptions(
            @Param("now") Instant now,
            @Param("statuses") Collection<SubscriptionStatus> statuses
    );

    @Query("SELECT s FROM SubscriptionEntity s JOIN FETCH s.plan WHERE s.user.id IN :userIds ORDER BY s.createdAt DESC")
    List<SubscriptionEntity> findByUserIdIn(@Param("userIds") Collection<UUID> userIds);
}
