package com.shop.commercemcp.application;

import com.shop.commercemcp.domain.ProductReviews;
import com.shop.commercemcp.domain.Rating;

import java.util.List;
import java.util.Map;

public interface ReviewClient {

    /** Product id -> rating. A product without reviews is missing. Empty if the reviews do not work now. */
    Map<Long, Rating> getRatings(List<Long> productIds);

    ProductReviews getReviews(Long productId);
}
