package com.scoreverse.commerce.application;

import com.scoreverse.catalog.domain.ProductStatus;
import com.scoreverse.catalog.domain.ProductVariantEntity;
import com.scoreverse.catalog.domain.ProductVisibility;
import com.scoreverse.catalog.infrastructure.ProductVariantRepository;
import com.scoreverse.commerce.api.dto.AddCartItemRequest;
import com.scoreverse.commerce.api.dto.CartLineResponse;
import com.scoreverse.commerce.api.dto.CartResponse;
import com.scoreverse.commerce.api.dto.UpdateCartItemRequest;
import com.scoreverse.commerce.domain.CartEntity;
import com.scoreverse.commerce.domain.CartItemEntity;
import com.scoreverse.commerce.infrastructure.CartItemRepository;
import com.scoreverse.commerce.infrastructure.CartRepository;
import com.scoreverse.common.exception.ApiException;
import com.scoreverse.common.exception.ErrorCode;
import com.scoreverse.identity.domain.UserEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;
    private final CommerceAuth commerceAuth;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductVariantRepository variantRepository,
            CommerceAuth commerceAuth
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.variantRepository = variantRepository;
        this.commerceAuth = commerceAuth;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart() {
        CartEntity cart = findOrEmptyCart(commerceAuth.requireUserId());
        return toResponse(cart);
    }

    @Transactional
    public CartResponse addItem(AddCartItemRequest request) {
        UserEntity user = commerceAuth.requireUser();
        CartEntity cart = findOrCreateCart(user);
        ProductVariantEntity variant = requirePurchasableVariant(request.variantId());

        CartItemEntity line = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId())
                .orElse(null);
        if (line == null) {
            line = new CartItemEntity();
            line.setId(UUID.randomUUID());
            line.setCart(cart);
            line.setVariant(variant);
            line.setQuantity(request.quantity());
            line.setCreatedAt(Instant.now());
        } else {
            line.setQuantity(line.getQuantity() + request.quantity());
        }
        cart.setUpdatedAt(Instant.now());
        cartRepository.save(cart);
        cartItemRepository.save(line);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse updateItem(UUID lineId, UpdateCartItemRequest request) {
        UUID userId = commerceAuth.requireUserId();
        CartItemEntity line = cartItemRepository.findById(lineId)
                .filter(item -> item.getCart().getUser().getId().equals(userId))
                .orElseThrow(() -> notFound("Cart item not found"));
        line.setQuantity(request.quantity());
        line.getCart().setUpdatedAt(Instant.now());
        cartRepository.save(line.getCart());
        cartItemRepository.save(line);
        return toResponse(line.getCart());
    }

    @Transactional
    public CartResponse removeItem(UUID lineId) {
        UUID userId = commerceAuth.requireUserId();
        CartItemEntity line = cartItemRepository.findById(lineId)
                .filter(item -> item.getCart().getUser().getId().equals(userId))
                .orElseThrow(() -> notFound("Cart item not found"));
        CartEntity cart = line.getCart();
        cartItemRepository.delete(line);
        cart.setUpdatedAt(Instant.now());
        cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public void clearCart(UUID userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            List<CartItemEntity> items = cartItemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId());
            cartItemRepository.deleteAll(items);
            cart.setUpdatedAt(Instant.now());
            cartRepository.save(cart);
        });
    }

    @Transactional(readOnly = true)
    public CartEntity requireNonEmptyCart(UUID userId) {
        CartEntity cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.CART_EMPTY, HttpStatus.BAD_REQUEST, "Cart is empty"));
        List<CartItemEntity> items = cartItemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId());
        if (items.isEmpty()) {
            throw new ApiException(ErrorCode.CART_EMPTY, HttpStatus.BAD_REQUEST, "Cart is empty");
        }
        return cart;
    }

    @Transactional(readOnly = true)
    public List<CartItemEntity> getCartItems(UUID cartId) {
        return cartItemRepository.findByCartIdOrderByCreatedAtAsc(cartId);
    }

    private CartEntity findOrEmptyCart(UUID userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            CartEntity empty = new CartEntity();
            empty.setId(UUID.randomUUID());
            return empty;
        });
    }

    private CartEntity findOrCreateCart(UserEntity user) {
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            CartEntity cart = new CartEntity();
            cart.setId(UUID.randomUUID());
            cart.setUser(user);
            cart.setUpdatedAt(Instant.now());
            return cartRepository.save(cart);
        });
    }

    private ProductVariantEntity requirePurchasableVariant(UUID variantId) {
        ProductVariantEntity variant = variantRepository.findById(variantId)
                .orElseThrow(() -> notFound("Variant not found"));
        var product = variant.getProduct();
        if (product.getStatus() != ProductStatus.PUBLISHED || product.getVisibility() != ProductVisibility.PUBLIC) {
            throw new ApiException(ErrorCode.VARIANT_NOT_AVAILABLE, HttpStatus.BAD_REQUEST, "Variant is not available");
        }
        return variant;
    }

    private CartResponse toResponse(CartEntity cart) {
        List<CartItemEntity> items = cart.getId() != null
                ? cartItemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId())
                : List.of();
        List<CartLineResponse> lines = items.stream().map(CartLineResponse::from).toList();
        long subtotal = lines.stream().mapToLong(CartLineResponse::lineTotal).sum();
        String currency = lines.isEmpty() ? "VND" : lines.getFirst().currency();
        return new CartResponse(lines, subtotal, currency);
    }

    private static ApiException notFound(String message) {
        return new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, message);
    }
}
