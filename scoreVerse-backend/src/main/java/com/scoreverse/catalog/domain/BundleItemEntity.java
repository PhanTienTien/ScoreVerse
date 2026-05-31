package com.scoreverse.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "bundle_items")
public class BundleItemEntity {

    @EmbeddedId
    private BundleItemId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("bundleProductId")
    @JoinColumn(name = "bundle_product_id", nullable = false)
    private ProductEntity bundleProduct;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("childVariantId")
    @JoinColumn(name = "child_variant_id", nullable = false)
    private ProductVariantEntity childVariant;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected BundleItemEntity() {
    }

    public BundleItemId getId() {
        return id;
    }

    public void setId(BundleItemId id) {
        this.id = id;
    }

    public ProductEntity getBundleProduct() {
        return bundleProduct;
    }

    public void setBundleProduct(ProductEntity bundleProduct) {
        this.bundleProduct = bundleProduct;
    }

    public ProductVariantEntity getChildVariant() {
        return childVariant;
    }

    public void setChildVariant(ProductVariantEntity childVariant) {
        this.childVariant = childVariant;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
