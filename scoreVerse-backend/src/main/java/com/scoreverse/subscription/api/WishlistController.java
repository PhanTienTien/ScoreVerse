package com.scoreverse.subscription.api;

import com.scoreverse.subscription.api.dto.WishlistItemResponse;
import com.scoreverse.subscription.application.WishlistService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    List<WishlistItemResponse> getWishlist() {
        return wishlistService.getWishlist();
    }

    @PutMapping("/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addToWishlist(@PathVariable UUID variantId) {
        wishlistService.addToWishlist(variantId);
    }

    @DeleteMapping("/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeFromWishlist(@PathVariable UUID variantId) {
        wishlistService.removeFromWishlist(variantId);
    }
}
