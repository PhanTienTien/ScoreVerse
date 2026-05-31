package com.scoreverse.subscription.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class WishlistItemId implements Serializable {

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "variant_id")
    private UUID variantId;

    protected WishlistItemId() {
    }

    public WishlistItemId(UUID userId, UUID variantId) {
        this.userId = userId;
        this.variantId = variantId;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getVariantId() {
        return variantId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        WishlistItemId that = (WishlistItemId) o;
        return Objects.equals(userId, that.userId) && Objects.equals(variantId, that.variantId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, variantId);
    }
}
