package com.scoreverse.media.application;

import com.scoreverse.catalog.domain.MediaAssetEntity;
import com.scoreverse.catalog.domain.MediaType;
import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductVisibility;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.security.AuthenticatedUser;
import com.scoreverse.subscription.domain.EntitlementPermission;
import com.scoreverse.subscription.domain.ResourceType;
import com.scoreverse.subscription.domain.SubscriptionStatus;
import com.scoreverse.subscription.infrastructure.EntitlementRepository;
import com.scoreverse.subscription.infrastructure.SubscriptionRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccessDecisionService {

    private static final List<SubscriptionStatus> EFFECTIVE_SUBSCRIPTION_STATUSES = List.of(
            SubscriptionStatus.ACTIVE,
            SubscriptionStatus.CANCELLED
    );

    private final EntitlementRepository entitlementRepository;
    private final SubscriptionRepository subscriptionRepository;

    public AccessDecisionService(
            EntitlementRepository entitlementRepository,
            SubscriptionRepository subscriptionRepository
    ) {
        this.entitlementRepository = entitlementRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Transactional(readOnly = true)
    public boolean isAllowed(MediaAccessAction action, MediaAssetEntity asset, UUID userId, UserRole role) {
        if (!isProductPubliclyVisible(asset)) {
            return role == UserRole.ADMIN;
        }
        return switch (action) {
            case VIEW_PREVIEW -> isPreviewType(asset.getMediaType());
            case STREAM_FULL_AUDIO -> canStreamFullAudio(userId, role, asset);
            case DOWNLOAD_FULL_PDF -> canDownloadFullPdf(userId, role, asset);
        };
    }

    public UUID currentUserIdOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.getId();
        }
        return null;
    }

    public UserRole currentRoleOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.getRole();
        }
        return null;
    }

    public String currentEmailOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.getUsername();
        }
        return null;
    }

    private boolean canStreamFullAudio(UUID userId, UserRole role, MediaAssetEntity asset) {
        if (role == UserRole.ADMIN) {
            return true;
        }
        if (userId == null || asset.getMediaType() != MediaType.AUDIO_FULL) {
            return false;
        }
        UUID variantId = resolveVariantId(asset);
        if (hasOwnedAudio(userId, variantId)) {
            return true;
        }
        return hasActivePro(userId);
    }

    private boolean canDownloadFullPdf(UUID userId, UserRole role, MediaAssetEntity asset) {
        if (role == UserRole.ADMIN) {
            return true;
        }
        if (userId == null || asset.getMediaType() != MediaType.PDF_ORIGINAL) {
            return false;
        }
        UUID variantId = resolveVariantId(asset);
        return entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                userId,
                EntitlementPermission.FULL_PDF,
                ResourceType.VARIANT,
                variantId
        );
    }

    private boolean hasOwnedAudio(UUID userId, UUID variantId) {
        return entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                userId,
                EntitlementPermission.FULL_AUDIO_PRODUCT,
                ResourceType.VARIANT,
                variantId
        );
    }

    private boolean hasActivePro(UUID userId) {
        return subscriptionRepository.findEffectiveSubscription(
                userId,
                Instant.now(),
                EFFECTIVE_SUBSCRIPTION_STATUSES
        ).isPresent()
                || entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                userId,
                EntitlementPermission.FULL_AUDIO_CATALOG,
                ResourceType.CATALOG,
                null
        );
    }

    private static UUID resolveVariantId(MediaAssetEntity asset) {
        if (asset.getVariant() != null) {
            return asset.getVariant().getId();
        }
        throw new IllegalStateException("Full media asset must be bound to a variant");
    }

    private static boolean isProductPubliclyVisible(MediaAssetEntity asset) {
        var product = asset.getProduct();
        return product.getStatus() == ProductStatus.PUBLISHED
                && product.getVisibility() == ProductVisibility.PUBLIC;
    }

    private static boolean isPreviewType(MediaType type) {
        return type == MediaType.PDF_PREVIEW_PAGE
                || type == MediaType.AUDIO_PREVIEW
                || type == MediaType.THUMBNAIL
                || type == MediaType.IMAGE_PREVIEW;
    }
}
