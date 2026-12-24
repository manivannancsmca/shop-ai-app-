package com.shop.productcommand.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** This customer bought and received this product, so they can write a review. */
@Entity
@Table(name = "verified_purchases")
public class VerifiedPurchase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerId;
    private Long productId;
    private Instant deliveredAt;

    protected VerifiedPurchase() {
        // JPA needs an empty constructor
    }

    public VerifiedPurchase(String customerId, Long productId, Instant deliveredAt) {
        this.customerId = customerId;
        this.productId = productId;
        this.deliveredAt = deliveredAt;
    }

    public String getCustomerId() {
        return customerId;
    }

    public Long getProductId() {
        return productId;
    }
}
