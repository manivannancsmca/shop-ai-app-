package com.shop.commercemcp.domain;

public record Rating(Long productId, double averageRating, long reviewCount) {
}
