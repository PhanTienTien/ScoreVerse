package com.scoreverse.commerce.application;

import com.scoreverse.catalog.domain.ProductEntity;
import com.scoreverse.catalog.domain.ProductType;
import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.catalog.domain.BundleItemEntity;
import com.scoreverse.catalog.infrastructure.BundleItemRepository;
import com.scoreverse.commerce.domain.OrderEntity;
import com.scoreverse.commerce.domain.OrderItemEntity;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.subscription.domain.EntitlementEntity;
import com.scoreverse.subscription.domain.EntitlementPermission;
import com.scoreverse.subscription.domain.EntitlementSourceType;
import com.scoreverse.subscription.domain.ResourceType;
import com.scoreverse.subscription.infrastructure.EntitlementRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntitlementGrantService {

    private final EntitlementRepository entitlementRepository;
    private final BundleItemRepository bundleItemRepository;

    public EntitlementGrantService(
            EntitlementRepository entitlementRepository,
            BundleItemRepository bundleItemRepository
    ) {
        this.entitlementRepository = entitlementRepository;
        this.bundleItemRepository = bundleItemRepository;
    }

    @Transactional
    public void grantForPaidOrder(OrderEntity order, List<OrderItemEntity> items) {
        UserEntity user = order.getUser();
        Instant now = Instant.now();
        for (OrderItemEntity item : items) {
            ProductVariantEntity variant = item.getVariant();
            ProductEntity product = variant.getProduct();
            if (product.getProductType() == ProductType.BUNDLE) {
                grantBundle(user, order.getId(), product.getId(), now);
            } else {
                grantVariantPermissions(user, order.getId(), variant, product.getProductType(), now);
            }
        }
    }

    @Transactional
    public void revokeForRefundedOrder(UUID orderId) {
        Instant now = Instant.now();
        entitlementRepository.findBySourceTypeAndSourceIdAndRevokedAtIsNull(EntitlementSourceType.ORDER, orderId)
                .forEach(entitlement -> {
                    entitlement.setRevokedAt(now);
                    entitlementRepository.save(entitlement);
                });
    }

    private void grantBundle(UserEntity user, UUID orderId, UUID bundleProductId, Instant now) {
        List<BundleItemEntity> children = bundleItemRepository.findByBundleProduct_IdOrderBySortOrderAsc(bundleProductId);
        for (BundleItemEntity child : children) {
            ProductVariantEntity variant = child.getChildVariant();
            grantVariantPermissions(user, orderId, variant, variant.getProduct().getProductType(), now);
        }
    }

    private void grantVariantPermissions(
            UserEntity user,
            UUID orderId,
            ProductVariantEntity variant,
            ProductType productType,
            Instant now
    ) {
        List<EntitlementPermission> permissions = permissionsFor(productType);
        for (EntitlementPermission permission : permissions) {
            createIfAbsent(user, orderId, permission, variant.getId(), now);
        }
    }

    private static List<EntitlementPermission> permissionsFor(ProductType productType) {
        return switch (productType) {
            case SHEET_MUSIC -> List.of(EntitlementPermission.FULL_PDF);
            case AUDIO -> List.of(EntitlementPermission.FULL_AUDIO_PRODUCT);
            case BUNDLE -> List.of(
                    EntitlementPermission.FULL_PDF,
                    EntitlementPermission.FULL_AUDIO_PRODUCT
            );
            default -> List.of();
        };
    }

    private void createIfAbsent(
            UserEntity user,
            UUID orderId,
            EntitlementPermission permission,
            UUID variantId,
            Instant now
    ) {
        if (entitlementRepository.existsByUserIdAndPermissionAndResourceTypeAndResourceIdAndRevokedAtIsNull(
                user.getId(),
                permission,
                ResourceType.VARIANT,
                variantId
        )) {
            return;
        }
        EntitlementEntity entitlement = new EntitlementEntity();
        entitlement.setId(UUID.randomUUID());
        entitlement.setUser(user);
        entitlement.setPermission(permission);
        entitlement.setResourceType(ResourceType.VARIANT);
        entitlement.setResourceId(variantId);
        entitlement.setSourceType(EntitlementSourceType.ORDER);
        entitlement.setSourceId(orderId);
        entitlement.setValidFrom(now);
        entitlement.setCreatedAt(now);
        entitlementRepository.save(entitlement);
    }
}
