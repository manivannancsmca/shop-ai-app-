package com.shop.productcommand.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/** What a customer thinks about a product. */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    private String customerId;
    private int rating;
    private String text;

    @Enumerated(EnumType.STRING)
    private ReviewStatus status;

    private Instant createdAt;
    private Instant updatedAt;

    /** So an admin never shows a text that the customer has just changed. */
    @Version
    private Long version;

    /** The words for the search of the admin, see SearchText. */
    private byte[] searchText;
    private byte[] productText;

    protected Review() {
        // JPA needs an empty constructor
    }

    public Review(Product product, String customerId, int rating, String text) {
        this.product = product;
        this.productText = product.toSearchText();
        this.customerId = customerId;
        this.status = ReviewStatus.VISIBLE;
        this.createdAt = Instant.now();
        change(rating, text);
    }

    /** A hidden review stays hidden. Otherwise the customer could bring it back with a small change. */
    public void change(int rating, String text) {
        if (rating < 1 || rating > 5) {
            throw new BusinessRuleException("INVALID_RATING", "Choose 1 to 5 stars.");
        }
        this.rating = rating;
        this.text = text;
        this.searchText = SearchText.of(text);
        this.updatedAt = Instant.now();
    }

    public void hide() {
        this.status = ReviewStatus.HIDDEN;
    }

    public void show() {
        this.status = ReviewStatus.VISIBLE;
    }

    public byte[] getSearchText() {
        return searchText;
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public int getRating() {
        return rating;
    }

    public String getText() {
        return text;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
