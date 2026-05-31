package com.scoreverse.subscription.application;

import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.catalog.infrastructure.ProductVariantRepository;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.infrastructure.UserRepository;
import com.scoreverse.identity.security.AuthenticatedUser;
import com.scoreverse.subscription.api.dto.WishlistItemResponse;
import com.scoreverse.subscription.domain.WishlistItemEntity;
import com.scoreverse.subscription.domain.WishlistItemId;
import com.scoreverse.subscription.infrastructure.WishlistRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;

    public WishlistService(
            WishlistRepository wishlistRepository,
            ProductVariantRepository variantRepository,
            UserRepository userRepository
    ) {
        this.wishlistRepository = wishlistRepository;
        this.variantRepository = variantRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<WishlistItemResponse> getWishlist() {
        UUID userId = requireUserId();
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(WishlistItemResponse::from)
                .toList();
    }

    @Transactional
    public void addToWishlist(UUID variantId) {
        UserEntity user = requireUser();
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
        UUID userId = requireUserId();
        wishlistRepository.deleteById(new WishlistItemId(userId, variantId));
    }

    private UUID requireUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.getId();
        }
        throw new ApiException(ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "Authentication required");
    }

    private UserEntity requireUser() {
        UUID userId = requireUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.AUTH_INVALID, HttpStatus.UNAUTHORIZED, "User not found"));
    }
}
