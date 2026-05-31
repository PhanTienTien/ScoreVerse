package com.scoreverse.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ProductTagId implements Serializable {

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "tag_id")
    private UUID tagId;

    protected ProductTagId() {
    }

    public ProductTagId(UUID productId, UUID tagId) {
        this.productId = productId;
        this.tagId = tagId;
    }

    public UUID getProductId() {
        return productId;
    }

    public UUID getTagId() {
        return tagId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ProductTagId that = (ProductTagId) o;
        return Objects.equals(productId, that.productId) && Objects.equals(tagId, that.tagId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, tagId);
    }
}
