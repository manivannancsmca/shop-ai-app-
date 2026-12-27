package com.shop.productquery.application;

/** The average of all reviews of one product, for example 4.3. */
public record ProductRating(Long productId, double averageRating) {
}
