package com.shop.productcommand.application;

/** The average of all visible reviews of one product, with one decimal, for example 4.3. */
public record RatingSummary(Long productId, double averageRating, long reviewCount) {

    public RatingSummary {
        averageRating = Math.round(averageRating * 10) / 10.0;
    }
}
