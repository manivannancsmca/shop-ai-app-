package com.shop.productcommand.api;

import com.shop.productcommand.domain.Review;

import java.time.Instant;

/** Everybody can read this, so it says nothing about who wrote the review. */
public record ReviewResponse(Long id, int rating, String text, Instant updatedAt) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(review.getId(), review.getRating(), review.getText(), review.getUpdatedAt());
    }
}
