package com.shop.productcommand.api;

import com.shop.productcommand.domain.Review;

import java.time.Instant;

public record AdminReviewResponse(Long id, Long productId, String productName, int rating, String text,
                                  String status, Instant updatedAt, Long version) {

    public static AdminReviewResponse from(Review review) {
        return new AdminReviewResponse(review.getId(), review.getProduct().getId(), review.getProduct().getName(),
                review.getRating(), review.getText(), review.getStatus().name(), review.getUpdatedAt(),
                review.getVersion());
    }
}
