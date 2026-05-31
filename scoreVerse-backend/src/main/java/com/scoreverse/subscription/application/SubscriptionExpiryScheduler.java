package com.scoreverse.subscription.application;

import com.scoreverse.subscription.domain.EntitlementSourceType;
import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import com.scoreverse.subscription.infrastructure.EntitlementRepository;
import com.scoreverse.subscription.infrastructure.SubscriptionRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SubscriptionExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionExpiryScheduler.class);

    private static final List<SubscriptionStatus> EXPIRABLE_STATUSES = List.of(
            SubscriptionStatus.ACTIVE,
            SubscriptionStatus.CANCELLED
    );

    private final SubscriptionRepository subscriptionRepository;
    private final EntitlementRepository entitlementRepository;

    public SubscriptionExpiryScheduler(
            SubscriptionRepository subscriptionRepository,
            EntitlementRepository entitlementRepository
    ) {
        this.subscriptionRepository = subscriptionRepository;
        this.entitlementRepository = entitlementRepository;
    }

    // Runs every hour; delay starts after previous execution completes
    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void expireSubscriptions() {
        Instant now = Instant.now();
        List<SubscriptionEntity> expired = subscriptionRepository.findExpiredSubscriptions(now, EXPIRABLE_STATUSES);
        if (expired.isEmpty()) {
            return;
        }

        for (SubscriptionEntity sub : expired) {
            sub.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(sub);

            // Revoke FULL_AUDIO_CATALOG entitlements granted by this subscription.
            // This is required because AccessDecisionService checks entitlements independently
            // of subscription period — without revoking, catalog audio access persists after expiry.
            entitlementRepository
                    .findBySourceTypeAndSourceIdAndRevokedAtIsNull(EntitlementSourceType.SUBSCRIPTION, sub.getId())
                    .forEach(entitlement -> {
                        entitlement.setRevokedAt(now);
                        entitlementRepository.save(entitlement);
                    });
        }

        log.info("Subscription expiry: expired {} subscription(s)", expired.size());
    }
}
