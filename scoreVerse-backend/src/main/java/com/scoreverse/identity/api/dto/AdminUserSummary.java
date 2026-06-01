package com.scoreverse.identity.api.dto;

import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.subscription.domain.SubscriptionEntity;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import java.time.Instant;
import java.util.UUID;

public record AdminUserSummary(
        UUID id,
        String email,
        UserRole role,
        UserStatus status,
        Instant createdAt,
        boolean hasPro,
        String planName,
        String subscriptionStatus,
        Instant subscriptionEnd
) {
    public static AdminUserSummary of(UserProfileResponse user, SubscriptionEntity sub) {
        if (sub == null) {
            return new AdminUserSummary(user.id(), user.email(), user.role(), user.status(),
                    user.createdAt(), false, null, null, null);
        }
        boolean active = (sub.getStatus() == SubscriptionStatus.ACTIVE
                || sub.getStatus() == SubscriptionStatus.CANCELLED)
                && sub.getCurrentPeriodEnd() != null
                && sub.getCurrentPeriodEnd().isAfter(Instant.now());
        return new AdminUserSummary(
                user.id(), user.email(), user.role(), user.status(), user.createdAt(),
                active,
                sub.getPlan().getName(),
                sub.getStatus().name(),
                sub.getCurrentPeriodEnd()
        );
    }
}
