package com.shop.productcommand.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * A product and its business rules.
 * There are no setters. Other classes must use methods like changePrice(),
 * so nobody can skip a rule by accident.
 */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String sku;
    private String name;
    private String description;
    private String brand;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    private BigDecimal price;
    private String currency;

    @Enumerated(EnumType.STRING)
    private ProductStatus status;

    @ElementCollection
    @CollectionTable(name = "product_attributes", joinColumns = @JoinColumn(name = "product_id"))
    @MapKeyColumn(name = "name")
    @Column(name = "value")
    private Map<String, String> attributes = new HashMap<>();

    /** Empty if the product has no photo. */
    private String photoId;

    /** JPA adds 1 on every change. It stops two admins from overwriting each other. */
    @Version
    private Long version;

    protected Product() {
        // JPA needs an empty constructor
    }

    /** A new product always starts as a draft. */
    public Product(String sku, String name, String description, String brand,
                   Category category, BigDecimal price, Map<String, String> attributes) {
        checkPrice(price);
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.brand = brand;
        this.category = category;
        this.price = price;
        this.currency = "INR"; // version 1 of the shop has one currency
        this.status = ProductStatus.DRAFT;
        this.attributes.putAll(attributes);
    }

    public void changeDetails(String name, String description, String brand,
                              Category category, Map<String, String> attributes) {
        checkNotRetired();
        this.name = name;
        this.description = description;
        this.brand = brand;
        this.category = category;
        this.attributes.clear();
        this.attributes.putAll(attributes);
    }

    public void changePrice(BigDecimal newPrice) {
        checkNotRetired();
        checkPrice(newPrice);
        this.price = newPrice;
    }

    /** Every review has a copy of this, so the search in the reviews does not read the products. */
    public byte[] toSearchText() {
        return SearchText.of(name, sku);
    }

    /** Null removes the photo. */
    public void changePhoto(String photoId) {
        checkNotRetired();
        this.photoId = photoId;
    }

    public void publish() {
        if (status != ProductStatus.DRAFT) {
            throw new BusinessRuleException("PRODUCT_NOT_DRAFT", "Only a draft product can be published.");
        }
        this.status = ProductStatus.PUBLISHED;
    }

    public void retire() {
        if (status != ProductStatus.PUBLISHED) {
            throw new BusinessRuleException("PRODUCT_NOT_PUBLISHED", "Only a published product can be retired.");
        }
        this.status = ProductStatus.RETIRED;
    }

    public boolean isPublished() {
        return status == ProductStatus.PUBLISHED;
    }

    private void checkPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new BusinessRuleException("INVALID_PRICE", "Enter a price above zero.");
        }
    }

    private void checkNotRetired() {
        if (status == ProductStatus.RETIRED) {
            throw new BusinessRuleException("PRODUCT_RETIRED", "A retired product cannot be changed.");
        }
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getBrand() {
        return brand;
    }

    public Category getCategory() {
        return category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getCurrency() {
        return currency;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public Map<String, String> getAttributes() {
        return attributes;
    }

    public String getPhotoId() {
        return photoId;
    }

    public Long getVersion() {
        return version;
    }
}
