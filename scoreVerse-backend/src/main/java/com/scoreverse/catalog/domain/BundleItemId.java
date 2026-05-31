package com.scoreverse.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class BundleItemId implements Serializable {

    @Column(name = "bundle_product_id")
    private UUID bundleProductId;

    @Column(name = "child_variant_id")
    private UUID childVariantId;

    protected BundleItemId() {
    }

    public BundleItemId(UUID bundleProductId, UUID childVariantId) {
        this.bundleProductId = bundleProductId;
        this.childVariantId = childVariantId;
    }

    public UUID getBundleProductId() {
        return bundleProductId;
    }

    public UUID getChildVariantId() {
        return childVariantId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BundleItemId that = (BundleItemId) o;
        return Objects.equals(bundleProductId, that.bundleProductId)
                && Objects.equals(childVariantId, that.childVariantId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bundleProductId, childVariantId);
    }
}
