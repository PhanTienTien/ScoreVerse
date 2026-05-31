package com.scoreverse.subscription.application;

import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.catalog.infrastructure.ProductVariantRepository;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.security.SecurityContextHelper;
import com.scoreverse.subscription.api.dto.WishlistItemResponse;
import com.scoreverse.subscription.domain.WishlistItemEntity;
import com.scoreverse.subscription.domain.WishlistItemId;
import com.scoreverse.subscription.infrastructure.WishlistRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductVariantRepository variantRepository;
    private final SecurityContextHelper securityContextHelper;

    public WishlistService(
            WishlistRepository wishlistRepository,
            ProductVariantRepository variantRepository,
            SecurityContextHelper securityContextHelper
    ) {
        this.wishlistRepository = wishlistRepository;
        this.variantRepository = variantRepository;
        this.securityContextHelper = securityContextHelper;
    }

    @Transactional(readOnly = true)
    public List<WishlistItemResponse> getWishlist() {
        UUID userId = securityContextHelper.requireUserId();
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(WishlistItemResponse::from)
                .toList();
    }

    @Transactional
    public void addToWishlist(UUID variantId) {
        UserEntity user = securityContextHelper.requireUser();
        ProductVariantEntity variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "Variant not found"));

        WishlistItemId id = new WishlistItemId(user.getId(), variantId);
        if (wishlistRepository.existsById(id)) {
            return;
        }

        WishlistItemEntity item = new WishlistItemEntity();
        item.setId(id);
        item.setUser(user);
        item.setVariant(variant);
        item.setCreatedAt(Instant.now());
        wishlistRepository.save(item);
    }

    @Transactional
    public void removeFromWishlist(UUID variantId) {
        UUID userId = securityContextHelper.requireUserId();
        wishlistRepository.deleteById(new WishlistItemId(userId, variantId));
    }
}
