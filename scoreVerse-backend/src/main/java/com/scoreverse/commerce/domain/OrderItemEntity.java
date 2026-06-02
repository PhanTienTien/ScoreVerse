package com.scoreverse.commerce.domain;

import com.scoreverse.catalog.domain.ProductEntity;
import com.scoreverse.catalog.domain.ProductVariantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "order_items")
public class OrderItemEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderEntity order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariantEntity variant;

    @Enumerated(EnumType.STRING)
    @Column(name = "line_type", nullable = false, length = 32)
    private OrderLineType lineType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bundle_product_id")
    private ProductEntity bundleProduct;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false)
    private Long unitPrice;

    // Snapshot columns — captured at checkout so library data stays permanent
    @Column(name = "variant_sku", length = 64)
    private String variantSku;

    @Column(name = "variant_title", length = 500)
    private String variantTitle;

    @Column(name = "product_title", length = 500)
    private String productTitle;

    @Column(name = "product_slug", length = 255)
    private String productSlug;

    @Column(length = 128)
    private String instrument;

    @Column(length = 128)
    private String genre;

    @Column(length = 64)
    private String difficulty;

    @Column(name = "musical_key", length = 32)
    private String musicalKey;

    public OrderItemEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public OrderEntity getOrder() {
        return order;
    }

    public void setOrder(OrderEntity order) {
        this.order = order;
    }

    public ProductVariantEntity getVariant() {
        return variant;
    }

    public void setVariant(ProductVariantEntity variant) {
        this.variant = variant;
    }

    public OrderLineType getLineType() {
        return lineType;
    }

    public void setLineType(OrderLineType lineType) {
        this.lineType = lineType;
    }

    public ProductEntity getBundleProduct() {
        return bundleProduct;
    }

    public void setBundleProduct(ProductEntity bundleProduct) {
        this.bundleProduct = bundleProduct;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Long getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(Long unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getVariantSku() { return variantSku; }
    public void setVariantSku(String variantSku) { this.variantSku = variantSku; }

    public String getVariantTitle() { return variantTitle; }
    public void setVariantTitle(String variantTitle) { this.variantTitle = variantTitle; }

    public String getProductTitle() { return productTitle; }
    public void setProductTitle(String productTitle) { this.productTitle = productTitle; }

    public String getProductSlug() { return productSlug; }
    public void setProductSlug(String productSlug) { this.productSlug = productSlug; }

    public String getInstrument() { return instrument; }
    public void setInstrument(String instrument) { this.instrument = instrument; }

    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getMusicalKey() { return musicalKey; }
    public void setMusicalKey(String musicalKey) { this.musicalKey = musicalKey; }
}
