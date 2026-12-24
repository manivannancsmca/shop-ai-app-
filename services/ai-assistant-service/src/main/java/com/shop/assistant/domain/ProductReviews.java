package com.shop.assistant.domain;

import java.util.List;

/** averageRating is null if there are no reviews. newestReviews has at most 10. */
public record ProductReviews(Double averageRating, long reviewCount, List<Review> newestReviews) {

    public record Review(int rating, String text) {
    }
}
