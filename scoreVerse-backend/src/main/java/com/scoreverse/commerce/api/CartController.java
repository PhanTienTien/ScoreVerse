package com.scoreverse.commerce.api;

import com.scoreverse.commerce.api.dto.AddCartItemRequest;
import com.scoreverse.commerce.api.dto.CartResponse;
import com.scoreverse.commerce.api.dto.UpdateCartItemRequest;
import com.scoreverse.commerce.application.CartService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    CartResponse getCart() {
        return cartService.getCart();
    }

    @PostMapping("/items")
    CartResponse addItem(@Valid @RequestBody AddCartItemRequest request) {
        return cartService.addItem(request);
    }

    @PatchMapping("/items/{lineId}")
    CartResponse updateItem(@PathVariable UUID lineId, @Valid @RequestBody UpdateCartItemRequest request) {
        return cartService.updateItem(lineId, request);
    }

    @DeleteMapping("/items/{lineId}")
    CartResponse removeItem(@PathVariable UUID lineId) {
        return cartService.removeItem(lineId);
    }
}
