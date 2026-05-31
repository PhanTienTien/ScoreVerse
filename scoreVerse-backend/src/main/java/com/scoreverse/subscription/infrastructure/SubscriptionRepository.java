package com.scoreverse.subscription.infrastructure;

import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
            @Param("activeStatuses") java.util.Collection<SubscriptionStatus> activeStatuses
    );
}
