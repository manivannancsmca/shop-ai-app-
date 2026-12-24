package com.shop.productcommand.api;

import java.util.List;

/** averageRating is null when there are no reviews. */
public record ReviewPageResponse(Double averageRating, List<ReviewResponse> reviews, int page, int size, long total) {
}
